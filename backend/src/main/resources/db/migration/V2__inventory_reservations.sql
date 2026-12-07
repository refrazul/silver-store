-- ==========================================
-- V2__inventory_reservations.sql
-- Aislamiento por tienda en pedidos/clientes y reservas de inventario.
-- Presupone una base recién creada (sin pedidos).
-- ==========================================

-- Enforzar relaciones dentro de la misma tienda

ALTER TABLE customers
ADD CONSTRAINT uq_customers_id_store
UNIQUE (id, store_id);

ALTER TABLE customer_orders
ADD CONSTRAINT uq_orders_id_store
UNIQUE (id, store_id);

ALTER TABLE customer_orders
DROP CONSTRAINT customer_orders_customer_id_fkey;

ALTER TABLE customer_orders
ADD CONSTRAINT fk_orders_customer_store
FOREIGN KEY (customer_id, store_id)
REFERENCES customers(id, store_id);

-- Agregar contexto de tienda a los detalles del pedido.

ALTER TABLE order_items
ADD COLUMN store_id BIGINT NOT NULL REFERENCES stores(id);

ALTER TABLE order_items
ADD CONSTRAINT fk_order_items_order_store
FOREIGN KEY (order_id, store_id)
REFERENCES customer_orders(id, store_id);

ALTER TABLE order_items
ADD CONSTRAINT fk_order_items_variant_store
FOREIGN KEY (variant_id, store_id)
REFERENCES product_variants(id, store_id);

-- Reservas de inventario

CREATE TABLE inventory_reservations (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id BIGINT NOT NULL REFERENCES stores(id),
    order_id BIGINT NOT NULL,
    variant_id BIGINT NOT NULL,
    quantity INTEGER NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    FOREIGN KEY (order_id, store_id)
        REFERENCES customer_orders(id, store_id),

    FOREIGN KEY (variant_id, store_id)
        REFERENCES product_variants(id, store_id),

    CHECK (quantity > 0),
    CHECK (status IN (
        'ACTIVE',
        'RELEASED',
        'CONSUMED',
        'EXPIRED'
    ))
);

CREATE INDEX idx_reservations_order
ON inventory_reservations(store_id, order_id);

CREATE INDEX idx_reservations_variant
ON inventory_reservations(store_id, variant_id, status);
