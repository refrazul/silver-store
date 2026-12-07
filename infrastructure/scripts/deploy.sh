#!/usr/bin/env bash
# Despliegue en el servidor: actualiza el código, respalda la base y reconstruye los contenedores.
# Lo invoca .github/workflows/deploy.yml por SSH, o manualmente desde /opt/silver-store.
set -euo pipefail
cd "$(dirname "$0")/../.."
COMPOSE="docker compose -f infrastructure/docker-compose.yml --env-file .env"

git fetch --all --prune
git checkout "${DEPLOY_REF:-main}"
git pull --ff-only

# Respaldo previo: las migraciones Flyway se aplican al arrancar el backend
if $COMPOSE ps --status running postgres | grep -q postgres; then
  infrastructure/scripts/backup.sh
fi

$COMPOSE up -d --build --remove-orphans
$COMPOSE ps
docker image prune -f
