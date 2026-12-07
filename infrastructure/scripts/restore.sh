#!/usr/bin/env bash
# Restaura un respaldo sobre la base indicada. Pruébalo periódicamente en una base de ensayo (US-041).
# Uso:  infrastructure/scripts/restore.sh infrastructure/backups/silverstore-20261207-030000.dump [base_destino]
set -euo pipefail

FILE="${1:?indica el archivo .dump}"
COMPOSE="docker compose -f infrastructure/docker-compose.yml --env-file .env"
set -a; source .env; set +a
TARGET_DB="${2:-${POSTGRES_DB}_restore_test}"

if [[ "$TARGET_DB" == "$POSTGRES_DB" ]]; then
  read -r -p "Vas a SOBRESCRIBIR la base productiva '$POSTGRES_DB'. Escribe el nombre para confirmar: " ok
  [[ "$ok" == "$POSTGRES_DB" ]] || { echo "Cancelado"; exit 1; }
  $COMPOSE stop backend
fi

$COMPOSE exec -T postgres psql -U "$POSTGRES_USER" -d postgres -c "DROP DATABASE IF EXISTS \"$TARGET_DB\";"
$COMPOSE exec -T postgres psql -U "$POSTGRES_USER" -d postgres -c "CREATE DATABASE \"$TARGET_DB\";"
$COMPOSE exec -T postgres pg_restore -U "$POSTGRES_USER" -d "$TARGET_DB" --no-owner < "$FILE"

echo "Restaurado en '$TARGET_DB'. Verificación rápida:"
$COMPOSE exec -T postgres psql -U "$POSTGRES_USER" -d "$TARGET_DB" -c \
  "SELECT (SELECT count(*) FROM products) productos, (SELECT count(*) FROM inventory_movements) movimientos, (SELECT max(version) FROM flyway_schema_history) migracion;"

[[ "$TARGET_DB" == "$POSTGRES_DB" ]] && $COMPOSE start backend || true
