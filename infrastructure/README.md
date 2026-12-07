# Infraestructura

| Archivo | Uso |
|---|---|
| `../docker-compose.yml` | Entorno local de desarrollo (PostgreSQL + backend + frontend con puertos directos) |
| `docker-compose.local.yml` | Entorno local con la topología de `infrastructure/` (Nginx HTTP + frontend + backend + PostgreSQL), sin S3 ni TLS |
| `docker-compose.yml` | Producción: + Nginx con HTTPS (Let's Encrypt); sólo se exponen los puertos 80/443 |
| `nginx/local.conf` | Configuración de Nginx en HTTP para `docker-compose.local.yml` |
| `nginx/templates/` | Proxy inverso de producción (HTTPS), HSTS, límite de peticiones, tamaño máximo de subida |
| `scripts/deploy.sh` | Actualiza código, respalda y reconstruye (usado por `deploy.yml`) |
| `scripts/backup.sh` / `restore.sh` | Respaldo diario con rotación (y copia a S3) / restauración probada |
| `scripts/init-cert.sh` / `renew-cert.sh` | Emisión y renovación del certificado |
| `scripts/create-github-issues.sh` | Carga el backlog (`docs/backlog`) como issues de GitHub |
| `aws/` | CORS del bucket, política pública de lectura de imágenes, política IAM mínima |

## Levantar en local con Docker (sin S3)

Usa `docker-compose.local.yml` para levantar toda la infraestructura localmente (PostgreSQL + backend + frontend + Nginx) guardando las fotografías en un volumen Docker local (`/media`), sin necesitar AWS S3 ni certificados TLS:

```bash
# Desde la raíz del repositorio (opcional: agregar --env-file .env)
docker compose -f infrastructure/docker-compose.local.yml up -d --build

# O desde infrastructure/
cd infrastructure && docker compose -f docker-compose.local.yml up -d --build
```

- Tienda: http://localhost:3000 (puedes cambiar el puerto con `LOCAL_PORT=8088`)
- Panel: http://localhost:3000/admin (`owner` / `ChangeMe-2026!` por defecto)
- Las imágenes subidas persisten en el volumen Docker `media` montado en `/app/data/media`.

Para detenerlo:

```bash
docker compose -f infrastructure/docker-compose.local.yml down
```

## Servidor (AWS Lightsail / VPS)

1. Instancia Ubuntu 24.04, 2 GB RAM mínimo. Abrir puertos 22, 80 y 443. IP estática.
2. Instalar Docker Engine + plugin compose. Clonar el repositorio en `/opt/silver-store`.
3. `cp .env.example .env` y definir **todos** los secretos (`JWT_SECRET` con `openssl rand -base64 48`,
   `POSTGRES_PASSWORD`, `BOOTSTRAP_OWNER_PASSWORD`, `DOMAIN`, S3).
4. Apuntar el DNS del dominio a la IP y ejecutar `infrastructure/scripts/init-cert.sh correo@dominio`.
5. `docker compose -f infrastructure/docker-compose.yml --env-file .env up -d --build`.
6. Entrar a `https://DOMINIO/admin`, iniciar sesión como propietario y **cambiar la contraseña**.
7. Programar en cron `backup.sh` (diario) y `renew-cert.sh` (semanal). Probar `restore.sh` antes del lanzamiento.

## Fotografías en S3

1. Crear el bucket (bloqueo de acceso público desactivado sólo para `stores/*`), aplicar `aws/bucket-policy.json`
   y `aws/s3-cors.json` (cambiar el dominio).
2. Usuario IAM o rol de instancia con `aws/iam-policy.json`.
3. En `.env`: `MEDIA_PROVIDER=s3`, `S3_BUCKET`, `AWS_REGION`,
   `MEDIA_PUBLIC_BASE_URL=https://BUCKET.s3.REGION.amazonaws.com` (o un dominio de CloudFront).

El navegador sube directo a S3 con una URL prefirmada de 10 minutos que fija tipo y tamaño; el backend sólo
registra la llave validada (`stores/{tienda}/products/{producto}/{uuid}.webp`).
