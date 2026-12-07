#!/usr/bin/env bash
# Renovación de certificados (cron semanal):
#   0 4 * * 1 cd /opt/silver-store && infrastructure/scripts/renew-cert.sh >> /var/log/silverstore-cert.log 2>&1
set -euo pipefail
COMPOSE="docker compose -f infrastructure/docker-compose.yml --env-file .env"
$COMPOSE run --rm certbot renew --webroot -w /var/www/certbot --quiet
$COMPOSE exec nginx nginx -s reload
