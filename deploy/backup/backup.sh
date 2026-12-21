#!/bin/bash
# 매일 DB 백업: Supabase public 스키마 → S3(날짜별 파일) → RDS에 복원(최신본 하나)
# CodeBuild가 SSM 값을 APP_ENV(/team13/env), BACKUP_ENV(/team13/backup)로 넘겨 줌 (둘 다 .env 형식)
set -euo pipefail

get() { printf '%s\n' "$1" | tr -d '\r' | grep -m1 "^$2=" | cut -d= -f2- || true; }

SRC=$(get "$APP_ENV" DB_URL); SRC=${SRC#jdbc:}
DST=$(get "$BACKUP_ENV" RDS_URL)
BUCKET=$(get "$BACKUP_ENV" BACKUP_BUCKET)
: "${SRC:?/team13/env 에 DB_URL 이 없습니다}" "${DST:?/team13/backup 에 RDS_URL 이 없습니다}" "${BUCKET:?/team13/backup 에 BACKUP_BUCKET 이 없습니다}"
FILE="re-view-$(TZ=Asia/Seoul date +%F).dump"

# Supabase 전용 스키마(auth, storage 등)와 권한은 RDS에 없어서 public 스키마만, 소유자·권한 없이 덤프
PGUSER=$(get "$APP_ENV" DB_USERNAME) PGPASSWORD=$(get "$APP_ENV" DB_PASSWORD) \
  pg_dump "$SRC" --schema=public --format=custom --no-owner --no-privileges --file="$FILE"

aws s3 cp "$FILE" "s3://$BUCKET/$FILE" --only-show-errors

# 한 트랜잭션으로 교체(덤프에 CREATE SCHEMA public 포함): 복원이 중간에 실패하면 RDS는 어제 백업 그대로 남음
pg_restore --no-owner --no-privileges --file=restore.sql "$FILE"
PGUSER=$(get "$BACKUP_ENV" RDS_USERNAME) PGPASSWORD=$(get "$BACKUP_ENV" RDS_PASSWORD) \
  psql "$DST" --single-transaction -v ON_ERROR_STOP=1 -q \
    -c 'DROP SCHEMA IF EXISTS public CASCADE' -f restore.sql \
    -c 'SELECT (SELECT count(*) FROM public.member) AS members, (SELECT max(version) FROM public.flyway_schema_history) AS flyway_version'

echo "백업 완료: s3://$BUCKET/$FILE"
