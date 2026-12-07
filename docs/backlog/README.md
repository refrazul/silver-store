# Backlog del MVP

Lista completa con prioridad y estado: [`issues.tsv`](issues.tsv). Para cargarla en GitHub Projects:
`infrastructure/scripts/create-github-issues.sh` (crea etiquetas P0/P1/P2, un milestone por épica y un issue por
historia pendiente).

Estados: `done` implementado y probado en este repositorio · `partial` base lista, falta lo indicado ·
`todo` pendiente (no es código o requiere decisiones del negocio).

## Pendientes y parciales

| ID | Qué falta |
|---|---|
| US-001 / US-002 | Naming (validar IMPI, dominio y redes) e identidad visual. El código usa "Silver Store" como nombre técnico; el nombre comercial se cambia en *Configuración* y los colores en `frontend/src/app/globals.css` (`:root`). |
| US-017 | Exportación CSV lista (`/admin/products/export.csv`). Falta **importación** CSV. |
| US-025 | Umbral configurable, contador en el resumen y filtro "existencias bajas". Falta notificación activa (correo/WhatsApp). |
| US-040 | Dominio y certificado: `infrastructure/scripts/init-cert.sh`. |
| US-041 | Scripts `backup.sh` / `restore.sh` listos; falta programarlos en cron y ensayar la restauración. |
| US-042 | Revisión de seguridad (OWASP ASVS nivel 1, escaneo de dependencias, pruebas de acceso entre roles en producción). |
| US-043 | Hay pruebas de integración de los flujos de inventario, pedidos y RBAC. Faltan pruebas end-to-end del navegador (Playwright). |
| US-044 | Lanzamiento con 30–50 productos capturados. |

## Criterios de aceptación

### US-008 — Gestión de roles
- [x] El propietario puede crear usuarios.
- [x] El propietario puede asignar roles; sólo él asigna OWNER y MANAGER (`USER_MANAGE_PRIVILEGED`).
- [x] Un usuario no puede ejecutar acciones no autorizadas (`@PreAuthorize` por permiso en cada endpoint).
- [x] Desactivar a un usuario o cambiar sus roles surte efecto en la siguiente petición.
- [x] La tienda conserva siempre al menos un propietario activo.
- [x] Todas las operaciones administrativas sensibles quedan registradas en `audit_logs`.

### US-013 — Gestión de variantes
- [x] Se puede crear más de una variante por producto.
- [x] Cada variante tiene un SKU único dentro de la tienda.
- [x] Cada variante puede tener un precio propio (si no, aplica el precio base).
- [x] Cada variante tiene inventario independiente.
- [x] No se permite eliminar una variante con movimientos históricos o pedidos: se desactiva.

### US-019 a US-024 — Inventario
- [x] Toda entrada y salida genera un movimiento inmutable (trigger en BD) con el saldo resultante.
- [x] Los ajustes exigen motivo; se registra el usuario.
- [x] Las existencias nunca se editan directamente: sólo por movimientos.
- [x] La fila de inventario se bloquea (`SELECT … FOR UPDATE`) al modificarla.
- [x] Una salida manual no puede tomar unidades reservadas para un pedido.
- [x] "Existencia inicial" sólo una vez por variante.

### US-028 a US-033 — Pedidos
- [x] Cada solicitud genera un identificador único legible (`PED-AAMMDD-XXXXX`).
- [x] Se guardan producto, variante, SKU, cantidad y precio al momento de solicitar.
- [x] La solicitud queda pendiente y **no** descuenta ni reserva inventario.
- [x] Confirmar reserva todo el pedido o nada; entregar consume la reserva y registra la venta; cancelar libera.
- [x] Solicitudes pendientes expiran automáticamente (48 h configurable).
- [x] El panel genera el mensaje de WhatsApp para avisar al cliente en cada estado.

## Siguientes iteraciones sugeridas
1. Importación CSV con validación previa y reporte de errores por fila (US-017).
2. Playwright: alta de producto con variantes → pedido → entrega (US-043).
3. Conversión automática a WebP y miniaturas (Lambda o procesamiento en backend).
4. Alertas de existencia baja por correo (US-025).
5. SaaS: resolución de tienda por dominio, Row Level Security y pruebas de aislamiento entre comercios.
