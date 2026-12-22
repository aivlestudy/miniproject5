#!/usr/bin/env bash
set -euo pipefail
tag="$1"
[[ "$tag" =~ ^run-[a-zA-Z0-9-]+$ ]]
[[ "$BACKEND_URI" =~ ^[0-9]{12}\.dkr\.ecr\.ap-northeast-2\.amazonaws\.com/team13-eks-backend$ ]]
[[ "$FRONTEND_URI" =~ ^[0-9]{12}\.dkr\.ecr\.ap-northeast-2\.amazonaws\.com/team13-eks-frontend$ ]]
python3 -c 'import ipaddress,sys
net=ipaddress.ip_network(sys.argv[1])
assert net.version==4 and net.prefixlen==32 and net.is_global, "Use the browser public IPv4/32"' "$CLIENT_CIDR"
mkdir -p out/k8s
sed -e "s|__BACKEND__|$BACKEND_URI:$tag|g" \
    -e "s|__FRONTEND__|$FRONTEND_URI:$tag|g" \
    -e "s|__CIDR__|$CLIENT_CIDR|g" k8s/deploy.yaml > out/k8s/deploy.yaml
if grep -Eq '__[A-Z]+__' out/k8s/deploy.yaml; then exit 1; fi
grep -E 'image:|replicas:' out/k8s/deploy.yaml
