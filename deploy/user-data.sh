#!/bin/bash
# Launch Template User data (Ubuntu Server 24.04 LTS, x86_64): 서버가 처음 뜰 때 1회 설치.
# 앱(JAR·React·nginx 설정)은 CodeDeploy가 ASG의 마지막 성공 버전을 자동으로 배포함
set -euxo pipefail
export DEBIAN_FRONTEND=noninteractive
# 첫 부팅 때 자동 보안 업데이트(unattended-upgrades)가 apt 잠금을 잡고 있으면 바로 실패하지 않고 최대 5분 대기
APT="apt-get -o DPkg::Lock::Timeout=300"
$APT update
$APT install -y openjdk-17-jre-headless nginx ruby-full curl unzip

# AWS CLI v2 (Ubuntu에는 기본 설치가 안 되어 있음, start.sh가 SSM을 읽을 때 씀)
curl -fsSL -o /tmp/awscliv2.zip https://awscli.amazonaws.com/awscli-exe-linux-x86_64.zip
unzip -q /tmp/awscliv2.zip -d /tmp
/tmp/aws/install

curl -fsSL -o /tmp/amazon-cloudwatch-agent.deb https://amazoncloudwatch-agent.s3.amazonaws.com/ubuntu/amd64/latest/amazon-cloudwatch-agent.deb
dpkg -i /tmp/amazon-cloudwatch-agent.deb

TOKEN=$(curl -sfX PUT http://169.254.169.254/latest/api/token -H "X-aws-ec2-metadata-token-ttl-seconds: 60")
REGION=$(curl -sf -H "X-aws-ec2-metadata-token: $TOKEN" http://169.254.169.254/latest/meta-data/placement/region)

curl -fsSL -o /tmp/codedeploy-install "https://aws-codedeploy-$REGION.s3.$REGION.amazonaws.com/latest/install"
chmod +x /tmp/codedeploy-install
/tmp/codedeploy-install auto
