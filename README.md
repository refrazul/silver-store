# Silver Store

Plataforma para una joyería de plata: catálogo público, pedidos por WhatsApp, inventario por variante con
trazabilidad completa y administración multiusuario con roles. Monolito modular preparado para evolucionar a SaaS.

> "Silver Store" es el nombre técnico provisional. Ver [docs/brand/naming.md](docs/brand/naming.md).

| Capa | Tecnología |
|---|---|
| Backend | Java 21 · Spring Boot 3.5 · Spring Security (JWT en cookie httpOnly) · Spring Data JPA · Flyway |
| Frontend | Vue 3 · JavaScript · Pinia · Vue Router · Vite |
| Datos | PostgreSQL 16 · AWS S3 (fotografías) |
| Operación | Docker Compose · Nginx + Let's Encrypt · GitHub Actions |

## Arranque rápido

Requisito: Docker Desktop.

```bash
cp .env.example .env
docker compose up --build
```

- Tienda: http://localhost:3000
- Panel: http://localhost:3000/admin — usuario `owner`, contraseña `ChangeMe-2026!` (cámbiala al entrar)
- API / Swagger: http://localhost:8080/swagger-ui.html

**Primer hito:** iniciar sesión → crear la categoría "Anillos" → *Nuevo producto* "Anillo corazón" con variantes
(tallas 6, 7 y 8) y existencias → subir su fotografía → verlo en la tienda → pedirlo por WhatsApp → confirmarlo y
entregarlo desde *Pedidos*.

## Desarrollo sin Docker para las apps

```bash
docker compose up -d postgres                # sólo la base de datos
cd backend && ./mvnw spring-boot:run         # http://localhost:8080  (Windows: mvnw.cmd)
cd frontend && npm install && npm run dev    # http://localhost:3000 (Vite reenvía /api al backend)
```

Pruebas:

```bash
cd backend && ./mvnw verify       # unitarias + integración con PostgreSQL (Testcontainers; se omiten sin Docker)
cd frontend && npm run lint && npm run build
```

## Estructura

```
backend/          API REST (módulos: identity, store, catalog, product, inventory, media, order, notification, audit)
  src/main/resources/db/migration/   V1 esquema · V2 reservas y aislamiento · V3 permisos e inmutabilidad
frontend/         Vue 3 SPA: views/store tienda pública · views/admin panel · stores Pinia · Nginx (Docker)
infrastructure/   docker-compose de producción, Nginx, respaldos, certificados, AWS, carga del backlog a GitHub
docs/             arquitectura · base de datos · API · backlog · guía de operación · marca
.github/workflows backend-ci · frontend-ci · deploy (manual por SSH)
```

## Reglas de negocio clave
- Cada combinación vendible (talla/modelo/acabado) es una **variante** con SKU y existencia propios.
- La existencia sólo cambia mediante **movimientos inmutables** (con usuario y motivo); la fila se bloquea
  durante la operación. **Disponible = existencia − reservado.**
- Una solicitud de WhatsApp **no** aparta mercancía; confirmarla la **reserva**; entregarla registra la **venta**;
  cancelarla **libera**.
- RBAC: Propietario, Gerente, Catálogo, Inventario y Pedidos; cada endpoint exige un permiso explícito y toda acción
  sensible queda en la bitácora de auditoría.

## Documentación
- [Arquitectura y seguridad](docs/architecture/README.md)
- [Base de datos y permisos por rol](docs/database/README.md)
- [API](docs/api/README.md)
- [Backlog, criterios de aceptación y pendientes](docs/backlog/README.md)
- [Guía de operación y captura de productos](docs/user-guide/README.md)
- [Despliegue en producción](infrastructure/README.md)
