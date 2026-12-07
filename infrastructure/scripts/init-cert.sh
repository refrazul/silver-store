#!/usr/bin/env bash
# Emite el primer certificado de Let's Encrypt. Requiere que el DNS de $DOMAIN apunte al servidor.
# Uso: infrastructure/scripts/init-cert.sh correo@dominio.com
set -euo pipefail
EMAIL="${1:?indica un correo para Let's Encrypt}"
COMPOSE="docker compose -f infrastructure/docker-compose.yml --env-file .env"
set -a; source .env; set +a

# Certificado temporal autofirmado para que nginx pueda arrancar
$COMPOSE run --rm --entrypoint sh certbot -c "
  mkdir -p /etc/letsencrypt/live/$DOMAIN &&
  [ -f /etc/letsencrypt/live/$DOMAIN/fullchain.pem ] ||
  openssl req -x509 -nodes -newkey rsa:2048 -days 1 -subj '/CN=$DOMAIN' \
    -keyout /etc/letsencrypt/live/$DOMAIN/privkey.pem -out /etc/letsencrypt/live/$DOMAIN/fullchain.pem"
$COMPOSE up -d nginx

$COMPOSE run --rm --entrypoint sh certbot -c "rm -rf /etc/letsencrypt/live/$DOMAIN /etc/letsencrypt/archive/$DOMAIN /etc/letsencrypt/renewal/$DOMAIN.conf"
$COMPOSE run --rm certbot certonly --webroot -w /var/www/certbot -d "$DOMAIN" \
  --email "$EMAIL" --agree-tos --no-eff-email
$COMPOSE exec nginx nginx -s reload
echo "Certificado emitido para $DOMAIN"
