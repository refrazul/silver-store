-- ==========================================
-- SILVER STORE - INITIAL DATABASE SCHEMA
-- PostgreSQL
-- Flyway: V1__initial_store_schema.sql
-- ==========================================

CREATE TABLE stores (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    slug VARCHAR(100) NOT NULL UNIQUE,
    whatsapp_number VARCHAR(20),
    currency CHAR(3) NOT NULL DEFAULT 'MXN',
    timezone VARCHAR(60) NOT NULL
        DEFAULT 'America/Mexico_City',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE roles (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(200)
);

CREATE TABLE permissions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(200)
);

CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL REFERENCES roles(id),
    permission_id BIGINT NOT NULL REFERENCES permissions(id),
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id BIGINT NOT NULL REFERENCES stores(id),
    username VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (store_id, username),
    UNIQUE (store_id, email)
);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id),
    role_id BIGINT NOT NULL REFERENCES roles(id),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE categories (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id BIGINT NOT NULL REFERENCES stores(id),
    parent_id BIGINT REFERENCES categories(id),
    name VARCHAR(120) NOT NULL,
    slug VARCHAR(140) NOT NULL,
    description TEXT,
    image_url TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (store_id, slug),
    UNIQUE (id, store_id)
);

CREATE TABLE products (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id BIGINT NOT NULL REFERENCES stores(id),
    category_id BIGINT NOT NULL,
    sku VARCHAR(80) NOT NULL,
    name VARCHAR(180) NOT NULL,
    slug VARCHAR(200) NOT NULL,
    description TEXT,
    material VARCHAR(80),
    finish VARCHAR(80),
    weight_grams NUMERIC(10,3),
    base_price NUMERIC(12,2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    FOREIGN KEY (category_id, store_id)
        REFERENCES categories(id, store_id),

    UNIQUE (store_id, sku),
    UNIQUE (store_id, slug),
    UNIQUE (id, store_id),

    CHECK (base_price >= 0),
    CHECK (weight_grams IS NULL OR weight_grams > 0)
);

CREATE TABLE product_variants (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    sku VARCHAR(100) NOT NULL,
    variant_name VARCHAR(120) NOT NULL,
    size VARCHAR(50),
    model VARCHAR(80),
    finish VARCHAR(80),
    price NUMERIC(12,2),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    FOREIGN KEY (product_id, store_id)
        REFERENCES products(id, store_id),

    UNIQUE (store_id, sku),
    UNIQUE (id, store_id),

    CHECK (price IS NULL OR price >= 0)
);

CREATE TABLE product_images (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    image_url TEXT NOT NULL,
    alt_text VARCHAR(200),
    position INTEGER NOT NULL DEFAULT 0,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,

    FOREIGN KEY (product_id, store_id)
        REFERENCES products(id, store_id)
);

CREATE TABLE inventory (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id BIGINT NOT NULL,
    variant_id BIGINT NOT NULL,
    quantity_on_hand INTEGER NOT NULL DEFAULT 0,
    quantity_reserved INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    FOREIGN KEY (variant_id, store_id)
        REFERENCES product_variants(id, store_id),

    UNIQUE (store_id, variant_id),

    CHECK (quantity_on_hand >= 0),
    CHECK (quantity_reserved >= 0),
    CHECK (quantity_reserved <= quantity_on_hand)
);

CREATE TABLE inventory_movements (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id BIGINT NOT NULL,
    variant_id BIGINT NOT NULL,
    user_id BIGINT REFERENCES users(id),
    movement_type VARCHAR(30) NOT NULL,
    quantity INTEGER NOT NULL,
    reason VARCHAR(250),
    reference_type VARCHAR(40),
    reference_id BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    FOREIGN KEY (variant_id, store_id)
        REFERENCES product_variants(id, store_id),

    CHECK (movement_type IN (
        'INITIAL',
        'PURCHASE',
        'SALE',
        'ADJUSTMENT',
        'RETURN'
    )),
    CHECK (quantity > 0)
);

CREATE TABLE customers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id BIGINT NOT NULL REFERENCES stores(id),
    full_name VARCHAR(150),
    phone VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE customer_orders (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id BIGINT NOT NULL REFERENCES stores(id),
    customer_id BIGINT REFERENCES customers(id),
    order_number VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    pickup_status VARCHAR(30) NOT NULL DEFAULT 'NOT_READY',
    subtotal NUMERIC(12,2) NOT NULL DEFAULT 0,
    total NUMERIC(12,2) NOT NULL DEFAULT 0,
    customer_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    UNIQUE (store_id, order_number),

    CHECK (status IN (
        'PENDING',
        'CONFIRMED',
        'PREPARING',
        'READY',
        'COMPLETED',
        'CANCELLED',
        'EXPIRED'
    ))
);

CREATE TABLE order_items (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES customer_orders(id),
    variant_id BIGINT REFERENCES product_variants(id),
    product_name VARCHAR(180) NOT NULL,
    variant_description VARCHAR(150),
    sku VARCHAR(100),
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(12,2) NOT NULL,
    line_total NUMERIC(12,2) NOT NULL,

    CHECK (quantity > 0),
    CHECK (unit_price >= 0),
    CHECK (line_total >= 0)
);

CREATE TABLE audit_logs (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id BIGINT NOT NULL REFERENCES stores(id),
    user_id BIGINT REFERENCES users(id),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id BIGINT,
    details JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ==========================================
-- INDEXES
-- ==========================================

CREATE INDEX idx_products_store_active
    ON products(store_id, active);

CREATE INDEX idx_products_category
    ON products(store_id, category_id);

CREATE INDEX idx_variants_product
    ON product_variants(store_id, product_id);

CREATE INDEX idx_inventory_variant
    ON inventory(store_id, variant_id);

CREATE INDEX idx_movements_variant_date
    ON inventory_movements(variant_id, created_at DESC);

CREATE INDEX idx_orders_store_status
    ON customer_orders(store_id, status, created_at DESC);

CREATE INDEX idx_order_items_order
    ON order_items(order_id);

CREATE INDEX idx_audit_store_date
    ON audit_logs(store_id, created_at DESC);

-- ==========================================
-- INITIAL ROLES
-- ==========================================

INSERT INTO roles (name, description) VALUES
('OWNER', 'Propietario de la tienda'),
('MANAGER', 'Administrador general'),
('CATALOG_ADMIN', 'Administración del catálogo'),
('INVENTORY_ADMIN', 'Administración de inventario'),
('ORDER_ADMIN', 'Administración de pedidos');

-- ==========================================
-- END V1
-- ==========================================
