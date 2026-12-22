#!/usr/bin/env bash
set -euo pipefail
cd "$CODEBUILD_SRC_DIR"
FE="$CODEBUILD_SRC_DIR_FrontendSource/my-app"
test -f "$FE/Dockerfile"
TAG="run-${CODEBUILD_BUILD_ID##*:}"
REGISTRY="${BACKEND_URI%%/*}"
test "$REGISTRY" = "${FRONTEND_URI%%/*}"
aws ecr get-login-password --region "$AWS_DEFAULT_REGION" |
  docker login --username AWS --password-stdin "$REGISTRY"
docker build -t "$BACKEND_URI:$TAG" .
docker build -t "$FRONTEND_URI:$TAG" "$FE"
docker push "$BACKEND_URI:$TAG"
docker push "$FRONTEND_URI:$TAG"
bash k8s/render.sh "$TAG"
