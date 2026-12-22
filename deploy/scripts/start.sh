#!/bin/bash
# SSM Parameter Store /team13/env(.env 내용 전체) → /etc/re-view.env, Spring·nginx·CloudWatch Agent (재)시작
set -euo pipefail

TOKEN=$(curl -sfX PUT http://169.254.169.254/latest/api/token -H "X-aws-ec2-metadata-token-ttl-seconds: 60")
REGION=$(curl -sf -H "X-aws-ec2-metadata-token: $TOKEN" http://169.254.169.254/latest/meta-data/placement/region)

# shortcut: 값에 따옴표·백슬래시가 있으면 systemd EnvironmentFile이 다르게 해석함, 그런 비밀번호를 쓰면 값을 따옴표로 감싸 기록
umask 077
aws ssm get-parameter --region "$REGION" --name /team13/env --with-decryption \
  --query Parameter.Value --output text | tr -d '\r' > /etc/re-view.env.tmp
grep -q '^DB_URL=' /etc/re-view.env.tmp || { echo "SSM /team13/env 에서 DB_URL을 읽지 못했습니다" >&2; exit 1; }
mv /etc/re-view.env.tmp /etc/re-view.env
umask 022

id re-view &>/dev/null || useradd --system --no-create-home --shell /usr/sbin/nologin re-view
install -d -o re-view -g re-view /var/log/re-view

systemctl daemon-reload
systemctl enable re-view
systemctl restart re-view

# 차별화 미션: 이 서버가 준 index.html에 서버 번호(AZ)·인스턴스 ID·사설 IP 표시 → 새로고침마다 ALB가 고른 서버가 보임
meta() { curl -sf -H "X-aws-ec2-metadata-token: $TOKEN" "http://169.254.169.254/latest/meta-data/$1"; }
AZ=$(meta placement/availability-zone); INSTANCE_ID=$(meta instance-id); PRIVATE_IP=$(meta local-ipv4)
INDEX=/var/www/re-view/index.html
grep -q 'id="server-info"' "$INDEX" || sed -i "s|</body>|<div id=\"server-info\" style=\"position:fixed;right:8px;bottom:8px;z-index:9999;padding:4px 8px;border-radius:6px;background:rgba(0,0,0,.65);color:#fff;font:12px monospace;pointer-events:none\">서버 ${AZ##*-} · $INSTANCE_ID · $PRIVATE_IP</div></body>|" "$INDEX"

# Ubuntu nginx 기본 사이트도 default_server라 우리 설정(conf.d/re-view.conf)과 충돌함
rm -f /etc/nginx/sites-enabled/default
nginx -t
systemctl enable nginx
systemctl restart nginx

/opt/aws/amazon-cloudwatch-agent/bin/amazon-cloudwatch-agent-ctl -a fetch-config -m ec2 -s \
  -c file:/opt/re-view/cloudwatch-agent.json
