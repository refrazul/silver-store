# API REST v1

Documentación interactiva (OpenAPI): `http://localhost:8080/swagger-ui.html` · JSON: `/v3/api-docs`
(se desactiva en producción con `SWAGGER_ENABLED=false`).

Autenticación: `POST /api/v1/auth/login` emite la cookie `ss_session` y también devuelve `accessToken` para clientes
API (`Authorization: Bearer …`). Los errores siguen RFC 7807 (`application/problem+json`) con `code` y, en validación,
`errors` por campo.

## Públicos (sin sesión)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/v1/store` | Nombre, WhatsApp, ubicación, horarios |
| GET | `/api/v1/categories` · `/api/v1/categories/{slug}` | Categorías activas |
| GET | `/api/v1/products?q&category&material&featured&sort&page&size` | Catálogo (`sort`: `price_asc`, `price_desc`, `name`) |
| GET | `/api/v1/products/materials` | Materiales para filtros |
| GET | `/api/v1/products/{slug}` | Ficha con variantes y disponibilidad |
| POST | `/api/v1/orders` | Registrar solicitud → `{orderNumber, total, whatsappUrl, message}` |
| POST | `/api/v1/auth/login` · `/api/v1/auth/logout` | Sesión |

## Panel (requieren sesión y el permiso indicado)

| Método | Ruta | Permiso |
|---|---|---|
| GET | `/api/v1/auth/me` · PUT `/api/v1/auth/password` | sesión |
| GET | `/api/v1/admin/dashboard` | sesión |
| GET/PUT | `/api/v1/admin/store` | PUT: STORE_SETTINGS |
| GET/POST/PUT | `/api/v1/admin/users`, `/{id}`, `/{id}/reset-password`, `/{id}/unlock`, GET `/admin/roles` | USER_MANAGE |
| GET | `/api/v1/admin/categories` | CATALOG_READ |
| POST/PUT/DELETE | `/api/v1/admin/categories[/{id}]` | CATEGORY_WRITE |
| GET | `/api/v1/admin/products?q&categoryId&active`, `/{id}`, `/export.csv`, `/{id}/variants` | CATALOG_READ |
| POST/PUT/DELETE | `/api/v1/admin/products[/{id}]`, `/{id}/variants[/{variantId}]` | PRODUCT_WRITE |
| POST | `/api/v1/admin/media/presign` | MEDIA_WRITE |
| POST/PUT/DELETE | `/api/v1/admin/products/{id}/images`, `/{imageId}/primary`, `/{imageId}` | MEDIA_WRITE |
| GET | `/api/v1/admin/inventory?q&lowStock`, `/movements?variantId` | INVENTORY_READ |
| POST | `/api/v1/admin/inventory/movements` | INVENTORY_WRITE |
| GET | `/api/v1/admin/orders?status&q`, `/{id}` | ORDER_READ |
| POST | `/api/v1/admin/orders/{id}/confirm`, `/prepare`, `/ready`, `/complete`, `/cancel`; PUT `/{id}/notes` | ORDER_WRITE |
| GET | `/api/v1/admin/audit?entityType&entityId` | AUDIT_READ |

## Ejemplos

```bash
# Crear producto sin tallas con existencia inicial (variante única)
curl -b cookies.txt -H 'Content-Type: application/json' -X POST http://localhost:3000/api/v1/admin/products -d '{
  "categoryId": 1, "sku": "ARE-0001", "name": "Arete gota", "material": "Plata 925",
  "basePrice": 349, "active": true, "featured": false, "defaultVariant": {"initialStock": 3}}'

# Agregar una talla con existencia inicial (requiere INVENTORY_WRITE)
curl -b cookies.txt -H 'Content-Type: application/json' -X POST http://localhost:3000/api/v1/admin/products/1/variants -d '{
  "sku": "ANI-0001-07", "size": "7", "active": true, "initialStock": 2}'

# Ajuste por merma (motivo obligatorio)
curl -b cookies.txt -H 'Content-Type: application/json' -X POST http://localhost:3000/api/v1/admin/inventory/movements -d '{
  "variantId": 2, "type": "ADJUSTMENT_OUT", "quantity": 1, "reason": "Pieza dañada"}'
```
