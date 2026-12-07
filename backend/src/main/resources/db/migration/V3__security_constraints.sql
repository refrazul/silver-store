-- ==========================================
-- V3__security_constraints.sql
-- Permisos RBAC, bloqueo de cuentas, movimientos inmutables
-- y columnas operativas para tienda, productos y pedidos.
-- ==========================================

-- ------------------------------------------
-- 1. Permisos y asignación a roles
-- ------------------------------------------

INSERT INTO permissions (code, description) VALUES
('STORE_SETTINGS',          'Configurar datos de la tienda'),
('USER_MANAGE',             'Administrar usuarios operativos'),
('USER_MANAGE_PRIVILEGED',  'Asignar roles OWNER y MANAGER'),
('AUDIT_READ',              'Consultar bitácora de auditoría'),
('CATALOG_READ',            'Consultar catálogo en el panel'),
('CATEGORY_WRITE',          'Crear y editar categorías'),
('PRODUCT_WRITE',           'Crear y editar productos y variantes'),
('MEDIA_WRITE',             'Subir y administrar fotografías'),
('INVENTORY_READ',          'Consultar existencias y movimientos'),
('INVENTORY_WRITE',         'Registrar entradas, salidas y ajustes'),
('ORDER_READ',              'Consultar pedidos'),
('ORDER_WRITE',             'Confirmar, preparar, entregar y cancelar pedidos');

-- OWNER: todos los permisos
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'OWNER';

-- MANAGER: todo excepto configuración de tienda y roles privilegiados
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'MANAGER'
  AND p.code NOT IN ('STORE_SETTINGS', 'USER_MANAGE_PRIVILEGED');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.code IN ('CATALOG_READ', 'CATEGORY_WRITE', 'PRODUCT_WRITE', 'MEDIA_WRITE', 'INVENTORY_READ')
WHERE r.name = 'CATALOG_ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.code IN ('CATALOG_READ', 'INVENTORY_READ', 'INVENTORY_WRITE')
WHERE r.name = 'INVENTORY_ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.code IN ('CATALOG_READ', 'INVENTORY_READ', 'ORDER_READ', 'ORDER_WRITE')
WHERE r.name = 'ORDER_ADMIN';

-- ------------------------------------------
-- 2. Usuarios: bloqueo por intentos fallidos
-- ------------------------------------------

ALTER TABLE users
    ADD COLUMN failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN locked_until TIMESTAMPTZ,
    ADD COLUMN last_login_at TIMESTAMPTZ,
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

-- ------------------------------------------
-- 3. Tienda: ubicación, horarios y umbral de existencias bajas
-- ------------------------------------------

ALTER TABLE stores
    ADD COLUMN address TEXT,
    ADD COLUMN opening_hours TEXT,
    ADD COLUMN maps_url TEXT,
    ADD COLUMN instagram_url TEXT,
    ADD COLUMN low_stock_threshold INTEGER NOT NULL DEFAULT 1
        CHECK (low_stock_threshold >= 0);

-- ------------------------------------------
-- 4. Productos: proveedor; imágenes: llave de almacenamiento
-- ------------------------------------------

ALTER TABLE products ADD COLUMN supplier VARCHAR(120);

ALTER TABLE product_images ADD COLUMN storage_key VARCHAR(300);
CREATE INDEX idx_images_product ON product_images(store_id, product_id, position);

-- Sólo una imagen principal por producto
CREATE UNIQUE INDEX uq_images_primary
    ON product_images(product_id) WHERE is_primary;

-- ------------------------------------------
-- 5. Movimientos de inventario: dirección explícita, saldo e inmutabilidad
-- ------------------------------------------

ALTER TABLE inventory_movements
    DROP CONSTRAINT inventory_movements_movement_type_check;

ALTER TABLE inventory_movements
    ADD CONSTRAINT inventory_movements_movement_type_check
    CHECK (movement_type IN (
        'INITIAL',         -- entrada: existencia inicial
        'PURCHASE',        -- entrada: compra a proveedor
        'RETURN',          -- entrada: devolución de cliente
        'ADJUSTMENT_IN',   -- entrada: ajuste positivo (requiere motivo)
        'SALE',            -- salida: venta entregada
        'ADJUSTMENT_OUT'   -- salida: merma, pérdida, daño (requiere motivo)
    ));

ALTER TABLE inventory_movements
    ADD COLUMN balance_after INTEGER NOT NULL DEFAULT 0;

ALTER TABLE inventory_movements
    ADD CONSTRAINT ck_movements_adjustment_reason
    CHECK (movement_type NOT IN ('ADJUSTMENT_IN', 'ADJUSTMENT_OUT')
           OR (reason IS NOT NULL AND length(trim(reason)) > 0));

CREATE INDEX idx_movements_store_date
    ON inventory_movements(store_id, created_at DESC);

CREATE OR REPLACE FUNCTION forbid_movement_changes() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'inventory_movements es inmutable: registre un movimiento compensatorio';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_inventory_movements_immutable
    BEFORE UPDATE OR DELETE ON inventory_movements
    FOR EACH ROW EXECUTE FUNCTION forbid_movement_changes();

-- ------------------------------------------
-- 6. Pedidos: cancelación, notas internas, estados de recolección
-- ------------------------------------------

ALTER TABLE customer_orders
    ADD COLUMN cancellation_reason VARCHAR(250),
    ADD COLUMN internal_notes TEXT,
    ADD COLUMN confirmed_at TIMESTAMPTZ,
    ADD COLUMN completed_at TIMESTAMPTZ;

ALTER TABLE customer_orders
    ADD CONSTRAINT ck_orders_pickup_status
    CHECK (pickup_status IN ('NOT_READY', 'READY', 'PICKED_UP'));

ALTER TABLE customer_orders
    ADD CONSTRAINT ck_orders_amounts
    CHECK (subtotal >= 0 AND total >= 0);

CREATE INDEX idx_customers_phone ON customers(store_id, phone);

-- Una reserva activa por pedido y variante
CREATE UNIQUE INDEX uq_reservations_active
    ON inventory_reservations(order_id, variant_id) WHERE status = 'ACTIVE';

-- Auditoría consultable por entidad
CREATE INDEX idx_audit_entity ON audit_logs(store_id, entity_type, entity_id);
