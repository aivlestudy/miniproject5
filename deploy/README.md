# AWS 배포 (최종안: CloudFront + ALB + Auto Scaling + 수동 승인 파이프라인)

리전은 Supabase와 같은 **ap-northeast-2 (서울)** 입니다. AWS 리소스 이름은 모두 `team13-`으로 시작합니다. 도메인 없이 CloudFront 기본 주소(`https://xxxx.cloudfront.net`)로 HTTPS를 씁니다.

```
코드 배포
GitHub miniproject5(main) ─┐
GitHub miniproject4(miniproject5) ─┴► CodePipeline ─► CodeBuild ─► 운영자 승인 ─► CodeDeploy
                                       (S3 아티팩트)   테스트·JAR·React   SNS 📧      ASG 한 대씩

사용자 요청                                        팀 VPC (NAT 없음)
사용자 ─HTTPS─► CloudFront ─HTTP─► IGW ─► ALB :80 ─► 대상 그룹 :80 (헬스체크 /actuator/health/liveness)
                                                     ├─ 퍼블릭 서브넷 2a: EC2 ─ nginx :80 ─ React
                                                     └─ 퍼블릭 서브넷 2c: EC2    └ /api/v1 → Spring :8080
                                                        (Auto Scaling Group: 최소 2, 최대 4, CPU 50%)
EC2 ─► Supabase(PostgreSQL·Storage), OpenAI ─ 외부 (IGW 경유)
Spring ─► SNS team13-events ─► 📧 운영자 (회원가입·완독)

모니터링
ALB·ASG·EC2 지표, nginx·Spring 로그 ─► CloudWatch ─경보─► SNS team13-alarms ─► 📧 팀
CodePipeline 실패 ─────────────────────────────────────────► SNS team13-alarms

DB 백업 (매일 04:00)
EventBridge Scheduler ─► CodeBuild team13-backup ─pg_dump─► S3 (날짜별 덤프, 30일 보관)
                                                 └─복원─► RDS PostgreSQL 17 (최신본 하나, 퍼블릭)
```

nginx가 화면 요청에는 React 파일을, `/api/v1/`과 `/actuator/health` 요청은 같은 서버의 Spring으로 넘깁니다. 화면과 API가 같은 주소라서 프론트는 `/api/v1` 상대경로로 빌드합니다.

## 이 폴더의 파일

| 파일 | 쓰는 곳 |
|---|---|
| `../buildspec.yml` | CodeBuild: 백엔드 테스트·JAR + 프론트 빌드 → CodeDeploy 묶음 하나 |
| `../appspec.yml` | CodeDeploy: 중지 → 복사 → 시작 → 헬스체크 (ALB 해제·등록은 CodeDeploy가 자동으로) |
| `nginx/re-view.conf` | nginx: React 제공, API·헬스체크 프록시, 업로드 10MB, 대기 180초 |
| `re-view.service` | systemd: Spring을 `127.0.0.1:8080`에서 실행, 로그 파일 `/var/log/re-view/app.log` |
| `scripts/start.sh` | SSM `/team13/env` → `/etc/re-view.env`, Spring·nginx·CloudWatch Agent (재)시작 |
| `scripts/validate.sh` | nginx를 거쳐 `/actuator/health`(DB 포함)와 React `index.html` 확인 |
| `cloudwatch-agent.json` | 로그 3개(`/re-view/app`, `nginx-access`, `nginx-error`) + 메모리·디스크 지표 |
| `user-data.sh` | Launch Template(Ubuntu 24.04): Java 17, nginx, AWS CLI, CloudWatch Agent, CodeDeploy Agent 설치 |
| `backup/buildspec.yml`, `backup/backup.sh` | 매일 DB 백업: Supabase `public` 스키마 → S3 → RDS 복원 |

## 설정 순서

### 1. SSM Parameter Store: 파라미터 하나 `/team13/env`

이름 `/team13/env`, 계층 **표준**, 유형 **보안 문자열**(KMS 키 `alias/aws/ssm`), 값에는 백엔드 `.env`와 같은 형식(`이름=값` 한 줄씩)으로 아래 항목을 붙여 넣습니다. 값 하나를 바꿀 때도 이 파라미터 전체를 편집하고, 표준 계층이라 4KB까지 들어갑니다. 바꾼 값은 다음 배포(또는 `start.sh` 재실행) 때 서버에 반영됩니다.

| 이름 | 값 |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | 서울 Supabase session pooler (5432) |
| `JWT_SECRET` | 모든 서버가 같은 값 (`openssl rand -base64 32`) |
| `SUPABASE_URL`, `SUPABASE_SECRET_KEY`, `SUPABASE_STORAGE_BUCKET` | Storage |
| `OPENAI_API_KEY` | AI 표지 생성 |
| `SNS_TOPIC_ARN` | 3번의 `team13-events` ARN |
| `CORS_ALLOWED_ORIGINS` | 7번에서 만든 `https://xxxx.cloudfront.net` (**없으면 로그인 등 POST가 403**) |

### 2. IAM Role

| Role | 권한 (인라인 정책 이름) |
|---|---|
| `team13-ec2` (Launch Template에 지정) | `AmazonSSMManagedInstanceCore`, `CloudWatchAgentServerPolicy`, `team13-ec2-app`: `ssm:GetParameter` (`parameter/team13/env`), `s3:GetObject`·`GetObjectVersion` (`codepipeline-ap-northeast-2-*/*`), `sns:Publish` (`team13-events`만) |
| `team13-codedeploy` | `AWSCodeDeployRole`, `team13-codedeploy-launch-template`: `ec2:RunInstances`, `ec2:CreateTags`, `iam:PassRole` (`role/team13-ec2`) (Launch Template을 쓰는 ASG라 필요) |
| CodeBuild `team13-build` 서비스 역할 | 콘솔 기본 + `team13-ssm-env-read`: `ssm:GetParameters` (`parameter/team13/env`) |
| CodePipeline 서비스 역할 | 콘솔 기본 + `team13-sns-approval-publish`: `sns:Publish` (승인 토픽), `team13-codedeploy-run`: `codedeploy:CreateDeployment`, `GetDeployment`, `GetDeploymentConfig`, `GetApplication`, `GetApplicationRevision`, `RegisterApplicationRevision` |
| CodeBuild `team13-backup` 서비스 역할 | 콘솔 기본 + `team13-backup-access`: `ssm:GetParameters` (`parameter/team13/env`, `parameter/team13/backup`), `s3:PutObject` (`team13-db-backup/*`) |

콘솔이 새로 만든 파이프라인 역할에는 SNS·CodeDeploy 권한이 없어서, 승인·배포 단계가 "권한 없음"으로 실패하면 위 인라인 정책을 넣고 재시도합니다.

### 3. SNS 토픽 3개와 이메일 구독

| 토픽 | 발행하는 곳 | 구독 |
|---|---|---|
| 승인 토픽 | CodePipeline 운영자 승인 단계 | 승인자 |
| `team13-alarms` | CloudWatch 경보, 파이프라인·백업 실패 알림 규칙 | 팀 |
| `team13-events` | Spring (`SnsNotifier`) | 운영자 `{"eventType": ["MEMBER_SIGNED_UP"]}`, 팀 `{"eventType": ["BOOK_COMPLETED"]}` |

메일로 온 **Confirm subscription**을 눌러야 받기 시작합니다. `team13-events` 구독 필터의 범위는 **메시지 속성**입니다.

### 4. 네트워크와 보안 그룹
- 팀 VPC: 퍼블릭 서브넷 2a·2c, IGW, 라우팅 `0.0.0.0/0 → IGW`. NAT가 없어서 서브넷의 **퍼블릭 IPv4 자동 할당**을 켭니다
- VPC 설정의 **DNS 확인·DNS 호스트 이름**을 켭니다 (꺼져 있으면 퍼블릭 RDS를 만들 수 없음)
- `team13-alb-sg`: 인바운드 80 ← CloudFront 관리형 prefix list `com.amazonaws.global.cloudfront.origin-facing` (ALB 주소로 직접 들어오는 HTTP 차단, 이 목록이 규칙 약 55개로 계산되어 80만 추가)
- `team13-ec2-sg`: 인바운드 80 ← `team13-alb-sg`. 8080은 열지 않음. 22는 팀원 각자 IP(`/32`)만 허용 (SSH 사용자 `ubuntu`, 키 페어는 추후), 키 없이 들어갈 때는 Session Manager

### 5. ALB, 대상 그룹, Launch Template, Auto Scaling
- 대상 그룹 `team13-tg`: HTTP 80, 헬스체크 **`/actuator/health/liveness`** 200, 간격 15초, 정상 2회·비정상 3회, deregistration delay 30초
  - liveness는 DB를 보지 않습니다. Supabase 장애 때 ASG가 멀쩡한 서버를 계속 갈아 끼우지 않게 하기 위해서입니다. DB까지 보는 `/actuator/health`는 배포 검증(`validate.sh`)에서 씁니다.
- ALB `team13-alb`: internet-facing, 서브넷 2a·2c, `team13-alb-sg`, 리스너 HTTP 80 → `team13-tg`, **idle timeout 180초** (AI 표지 생성)
- Launch Template `team13-lt`: **Ubuntu Server 24.04 LTS (x86_64)**, t3.small, `team13-ec2-sg`, 서브넷은 넣지 않음, gp3 16GiB, 태그 `Name=team13-app`, IAM Role `team13-ec2`, 메타데이터 V2만, User data = `user-data.sh`
- Auto Scaling Group `team13-asg`: 템플릿 버전 Latest, 서브넷 2a·2c, `team13-tg` 연결, **최소 2 · 원하는 2 · 최대 4**, 대상 추적 평균 CPU **50%**
  - 헬스체크 유형은 처음엔 **EC2**로 만들고, 첫 배포가 성공해 대상이 healthy가 된 뒤 **ELB**(유예 기간 300초)로 바꿉니다. 앱이 없는 상태에서 ELB로 켜면 ASG가 서버를 계속 교체합니다.

### 6. CodeDeploy
애플리케이션 `team13` (EC2/온프레미스) → 배포 그룹 `team13-dg`: 서비스 역할 `team13-codedeploy`, **현재 위치(In-place)**, Auto Scaling 그룹 `team13-asg`, Systems Manager 에이전트 설치 **안 함**(user-data가 설치), **`CodeDeployDefault.OneAtATime`**, 로드 밸런싱 `team13-tg`, 실패하면 롤백

블루/그린은 배포마다 ASG를 새 이름으로 복제해서 경보·지표가 어긋나므로 쓰지 않습니다.

ASG가 새 서버를 띄우면 CodeDeploy가 마지막으로 성공한 버전을 자동으로 설치합니다.

### 7. CloudFront
- 요금제 **종량제**, 배포 유형 **단일 웹 사이트 또는 앱**, 이름 `team13-cf`, WAF 끔
- 오리진: `team13-alb`, **HTTP only**, 포트 80, 응답 시간 초과 60초 (연결 시간 초과 10초·연결 유지 5초는 기본값)
- 기본 Behavior: **Redirect HTTP to HTTPS**, 모든 HTTP 메서드, 캐시 정책 `CachingDisabled`, 오리진 요청 정책 `AllViewerExceptHostHeader`
- (선택) Behavior `/assets/*`: 캐시 정책 `CachingOptimized` (해시가 붙은 빌드 파일이라 캐시해도 안전)
- 만든 뒤 배포 주소를 1번의 `CORS_ALLOWED_ORIGINS`에 넣습니다.

### 8. CodePipeline (V2)
GitHub 연결 `team13-github` (CodeConnections)

1. Source: GitHub (CodeConnections) 액션 2개 (괄호 안은 **출력 아티팩트 이름**)
   - 백엔드: `aivlestudy/miniproject5`, `main` (`BackendSource`, 생성 마법사가 만든 `SourceArtifact` 그대로여도 됨)
   - 프론트: `aivlestudy/miniproject4`, `miniproject5` (**정확히 `FrontendSource`**: CodeBuild는 두 번째 소스 경로를 출력 아티팩트 이름으로 `$CODEBUILD_SRC_DIR_FrontendSource`에 넣고, `buildspec.yml`이 이 변수를 씀. 액션 이름은 상관없음)
2. Build: CodeBuild `team13-build` (Amazon Linux 표준 이미지 5.0), 입력 아티팩트 두 개, **Primary source는 백엔드 아티팩트**
3. **운영자 승인**: Manual approval, 승인 토픽
4. Deploy: CodeDeploy `team13` / `team13-dg`, 입력 아티팩트 `BuildArtifact`

파이프라인 이름 `team13-pipeline`, 실행 모드 QUEUED. 알림 규칙 `team13-pipeline-fail`: 파이프라인 "실패" → `team13-alarms`. 어느 저장소에 push해도 파이프라인이 실행됩니다.

### 9. CloudWatch 경보 → `team13-alarms`
로그 그룹 `/re-view/app`, `/re-view/nginx-access`, `/re-view/nginx-error`는 Agent가 만들고, 보존 기간 14일은 따로 설정합니다. 경보 이름은 `team13-`으로 시작하고, 5xx·비정상 서버·응답 시간·ERROR 경보는 누락된 데이터를 정상으로 처리합니다.

| 경보 | 조건 |
|---|---|
| ALB `HTTPCode_Target_5XX_Count` | 5분 합계 > 5 |
| ALB `UnHealthyHostCount` | ≥ 1 (5분) |
| ALB `TargetResponseTime` p95 | > 1초 (5분) |
| ASG 평균 `CPUUtilization` | > 80% (10분, 최대 4대까지 늘린 뒤에도 과부하) |
| CWAgent `mem_used_percent` (ASG) | > 85% (10분) |
| `/re-view/app` 지표 필터 `ERROR` | 5분 합계 > 10 |

### 10. DB 백업: Supabase → S3 → RDS (매일 04:00)
메인 DB는 Supabase이고, RDS는 매일 갱신되는 사본입니다. Supabase 전용 스키마(auth, storage 등)는 RDS에 없어서 우리 테이블이 있는 `public` 스키마만 백업합니다. 복원은 한 트랜잭션이라, 실패하면 RDS는 전날 사본 그대로 남고 빌드가 실패로 표시됩니다.

| 리소스 | 설정 |
|---|---|
| S3 `team13-db-backup` | 퍼블릭 액세스 차단, 수명 주기 규칙: 30일 지난 객체 삭제 |
| 보안 그룹 `team13-rds-sg` | 인바운드 5432 ← CodeBuild 서울 IP 대역 `13.124.145.16/29`, `3.38.90.8/29`, `3.43.10.128/25` ([ip-ranges.json](https://ip-ranges.amazonaws.com/ip-ranges.json)의 `CODEBUILD`·`ap-northeast-2`) |
| RDS `team13-backup-db` | **전체 구성**으로 생성, PostgreSQL **17** (Supabase와 같은 메이저 버전), db.t4g.micro, gp3 20GB, 단일 AZ, 자격 증명 자체 관리, 팀 VPC, **퍼블릭 액세스 예**, `team13-rds-sg` |
| SSM `/team13/backup` (보안 문자열) | `RDS_URL=postgresql://<RDS 엔드포인트>:5432/postgres?sslmode=require`, `RDS_USERNAME`, `RDS_PASSWORD`, `BACKUP_BUCKET=team13-db-backup` |
| CodeBuild `team13-backup` | 소스 GitHub `miniproject5` `main`(웹훅 끔), buildspec `deploy/backup/buildspec.yml`, 컨테이너 모드 Amazon Linux standard 5.0, 서비스 역할 `team13-backup-service-role` (2번 표의 권한), 알림 규칙 `team13-backup-fail`: 빌드 실패 → `team13-alarms` |
| EventBridge Scheduler `team13-backup-daily` | `cron(0 4 * * ? *)` 시간대 Asia/Seoul, 대상 CodeBuild `StartBuild` → `team13-backup` |

되살릴 때는 RDS를 그대로 쓰거나, S3의 덤프를 `pg_restore --no-owner --no-privileges -d <DB 주소> re-view-YYYY-MM-DD.dump`로 복원합니다.

## 확인
- [ ] `https://xxxx.cloudfront.net` 접속, 로그인, 책 꽂기, 새로고침한 화면 경로, 없는 API 경로가 JSON 404
- [ ] `http://` 접속이 `https://`로 바뀌고, ALB 주소로 직접 접속하면 막힘
- [ ] push → 승인 메일 → 승인하면 한 대씩 배포, 거절하면 기존 버전 유지
- [ ] 헬스체크가 실패하는 버전은 첫 서버에서 멈추고 롤백, `team13-alarms` 메일
- [ ] 서버 한 대를 종료해도 서비스가 이어지고 ASG가 새 서버를 채움 (새 서버에도 자동 배포)
- [ ] 회원가입·완독 메일, AI 표지 생성(`low` 품질)
- [ ] CodeBuild `team13-backup` 수동 실행 → S3에 덤프 파일, RDS에 테이블 6개

## 알려진 제한
- **AI 표지 시간**: Spring·nginx·ALB는 180초까지 기다리지만 CloudFront는 60초입니다. `high` 품질이 60초를 넘으면 504이므로 Service Quotas에서 오리진 응답 제한 시간을 최대 180초로 상향 요청합니다.
- **CloudFront → ALB 구간은 HTTP**입니다 (도메인이 없어 ALB에 인증서를 붙일 수 없음). 도메인을 연결하면 ACM 인증서로 이 구간도 HTTPS로 바꿉니다.
- **DB 연결 수**: 서버 최대 4대 × Hikari 3 = 12개이고, Supabase session pooler 한도는 15개입니다. 팀원 로컬 실행까지 같은 DB를 쓰면 넘칠 수 있습니다.
- CodeBuild 테스트는 운영과 같은 Supabase DB에 연결합니다.
- **백업 RDS 보안 그룹**은 AWS가 공개한 CodeBuild IP 대역 기준입니다. AWS가 대역을 바꾸면 백업이 연결 시간 초과로 실패하니, 그때 ip-ranges.json을 다시 보고 규칙을 고칩니다.
