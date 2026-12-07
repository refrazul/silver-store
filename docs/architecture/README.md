# Arquitectura

Monolito modular: un backend Spring Boot separado por dominio funcional, un frontend Vue 3 (SPA) y PostgreSQL.
Sin microservicios ni Kubernetes; la separación por módulos permite extraer piezas más adelante si hiciera falta.

```
Navegador ──HTTPS──> Nginx ──> Nginx + SPA Vue (frontend:80) ──/api, /media, /sitemap.xml──> Spring Boot (backend:8080) ──> PostgreSQL
                                                                                                └──> S3 (fotografías)
Cliente ── wa.me ──> WhatsApp Business de la tienda
```

## Decisiones

| Tema | Decisión | Motivo |
|---|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Data JPA, Flyway | Pedido en la especificación; 3.5 es la última línea 3.x |
| Frontend | Vue 3 + JavaScript, Pinia (estado), Vue Router, Vite; CSS propio | SPA estática servida por Nginx; SEO con título/meta por ruta, JSON-LD de producto y `sitemap.xml`/`robots.txt` generados por el backend |
| Sesión | JWT HS256 en cookie **httpOnly + SameSite=Strict** (8 h) | El token no es accesible desde JavaScript; mismo origen: Nginx (o el proxy de Vite en desarrollo) reenvía `/api` al backend |
| Autorización | RBAC: roles → permisos (tabla `permissions`), `@PreAuthorize` por endpoint | Permisos finos sin tocar código al crear roles |
| Revalidación | Usuario activo, no bloqueado y permisos se leen de la BD en cada petición | Revocar acceso es inmediato |
| Contraseñas | BCrypt (costo 12); bloqueo 15 min tras 5 intentos | |
| Inventario | Fila bloqueada `FOR UPDATE`, movimientos inmutables, reservas en tabla propia | Evita vender la misma pieza dos veces |
| Fotografías | URL prefirmada S3 (subida directa del navegador); modo local para desarrollo | El backend no transporta los archivos |
| Multi-tienda | `store_id` en todas las tablas y FKs compuestas `(id, store_id)` | Preparado para SaaS sin rehacer el modelo |

## Módulos del backend (`com.silverstore`)

| Módulo | Responsabilidad |
|---|---|
| `identity` | Login, usuarios, roles, permisos |
| `store` | Datos de la tienda, bootstrap del propietario, resumen del panel |
| `catalog` | Categorías |
| `product` | Productos, variantes, fotografías, catálogo público, exportación CSV |
| `inventory` | Existencias, movimientos, reservas (`InventoryService` es el único que modifica existencias) |
| `media` | Almacenamiento de imágenes (local / S3) |
| `order` | Solicitudes, ciclo de vida del pedido, expiración |
| `notification` | Mensajes y enlaces de WhatsApp |
| `audit` | Bitácora de acciones sensibles |
| `common` | Seguridad, errores (RFC 7807), paginación, utilidades |

Cada módulo tiene `controller/ service/ repository/ entity/ dto/`. Los controladores nunca acceden a repositorios
para escribir: todo cambio pasa por un servicio transaccional que además registra auditoría.

## Ciclo de un pedido

```
PENDING ──confirm──> CONFIRMED ──prepare──> PREPARING ──ready──> READY ──complete──> COMPLETED
   │  (reserva existencias)  │                    │                │   (salida SALE, consume reserva)
   │                         └──────────── cancel (libera reservas) ┘
   └── expira a las 48 h ──> EXPIRED (no tenía reservas)
```

## Seguridad aplicada
- Endpoints `/api/v1/admin/**` autenticados y con permiso explícito; todo lo no listado se niega (`denyAll`).
- La cookie sólo se lee en rutas `/admin` y `/auth/me`: una cookie vencida nunca rompe el catálogo público.
- Límite de peticiones en login y pedidos públicos (aplicación + Nginx).
- Validación de entrada (Bean Validation), errores sin trazas, CSV protegido contra inyección de fórmulas.
- Imágenes: tipo (JPG/PNG/WebP) y tamaño (5 MB) validados al prefirmar y al recibir; llaves con UUID por tienda/producto.
- Cabeceras: HSTS (Nginx), `X-Frame-Options: DENY`, `nosniff`, `Referrer-Policy`.

## Hacia SaaS
1. Resolver la tienda pública por dominio/subdominio en `StoreContext` (hoy: `STORE_SLUG`).
2. Row Level Security en PostgreSQL con `store_id` de sesión, y pruebas de acceso entre comercios.
3. Roles por tienda (`user_roles` ya cuelga de usuarios con `store_id`).
4. Almacenamiento y límites por plan.
