#!/usr/bin/env bash
# Respaldo de PostgreSQL (formato custom) con rotación y copia opcional a S3.
# Uso (cron diario, 03:00):
#   0 3 * * * cd /opt/silver-store && infrastructure/scripts/backup.sh >> /var/log/silverstore-backup.log 2>&1
set -euo pipefail

COMPOSE="docker compose -f infrastructure/docker-compose.yml --env-file .env"
BACKUP_DIR="${BACKUP_DIR:-infrastructure/backups}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"
STAMP="$(date +%Y%m%d-%H%M%S)"

set -a; source .env; set +a
mkdir -p "$BACKUP_DIR"
FILE="$BACKUP_DIR/silverstore-$STAMP.dump"

$COMPOSE exec -T postgres pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc > "$FILE"
echo "[$(date -Is)] Respaldo creado: $FILE ($(du -h "$FILE" | cut -f1))"

if [[ -n "${BACKUP_S3_URI:-}" ]]; then
  aws s3 cp "$FILE" "$BACKUP_S3_URI/" --only-show-errors
  echo "[$(date -Is)] Copiado a $BACKUP_S3_URI"
fi

find "$BACKUP_DIR" -name 'silverstore-*.dump' -mtime +"$RETENTION_DAYS" -print -delete
