# Base de datos

PostgreSQL 16. Migraciones Flyway en `backend/src/main/resources/db/migration`, aplicadas al arrancar el backend.
**Nunca edites una migración ya aplicada**: crea `V4__…sql`, `V5__…sql`.

| Migración | Contenido |
|---|---|
| `V1__initial_store_schema.sql` | Esquema base de la especificación: tiendas, usuarios/roles, catálogo, variantes, inventario, movimientos, pedidos, auditoría |
| `V2__inventory_reservations.sql` | Aislamiento por tienda en clientes/pedidos/partidas (FKs compuestas) y tabla `inventory_reservations` |
| `V3__security_constraints.sql` | Permisos RBAC y su asignación a roles; bloqueo de cuentas; movimientos con dirección explícita (`ADJUSTMENT_IN/OUT`), saldo y **trigger de inmutabilidad**; motivo obligatorio en ajustes; una imagen principal por producto; datos de ubicación/horarios; campos de cancelación y fechas del pedido |

## Reglas que garantiza la base (no sólo la aplicación)
- `quantity_reserved <= quantity_on_hand`, ambos ≥ 0.
- `inventory_movements` no admite `UPDATE` ni `DELETE`.
- Ajustes sin motivo son rechazados.
- SKU único por tienda (producto y variante), slug único por tienda.
- Toda relación producto/variante/inventario/pedido/reserva pertenece a la misma tienda (FK `(id, store_id)`).
- Una sola reserva activa por pedido y variante; una sola imagen principal por producto.

## Disponibilidad

```
disponible = quantity_on_hand - quantity_reserved
```

Se calcula siempre a partir de `inventory`; el catálogo no guarda un estado de disponibilidad aparte.

## Permisos por rol (V3)

| Permiso | OWNER | MANAGER | CATALOG_ADMIN | INVENTORY_ADMIN | ORDER_ADMIN |
|---|:-:|:-:|:-:|:-:|:-:|
| STORE_SETTINGS | ✓ | | | | |
| USER_MANAGE | ✓ | ✓ | | | |
| USER_MANAGE_PRIVILEGED | ✓ | | | | |
| AUDIT_READ | ✓ | ✓ | | | |
| CATALOG_READ | ✓ | ✓ | ✓ | ✓ | ✓ |
| CATEGORY_WRITE / PRODUCT_WRITE / MEDIA_WRITE | ✓ | ✓ | ✓ | | |
| INVENTORY_READ | ✓ | ✓ | ✓ | ✓ | ✓ |
| INVENTORY_WRITE | ✓ | ✓ | | ✓ | |
| ORDER_READ / ORDER_WRITE | ✓ | ✓ | | | ✓ |

## Respaldos
`infrastructure/scripts/backup.sh` (pg_dump diario, rotación 14 días, copia opcional a S3) y `restore.sh`
(restaura en una base de ensayo y muestra un conteo de verificación).
