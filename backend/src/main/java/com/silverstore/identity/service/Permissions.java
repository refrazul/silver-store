package com.silverstore.identity.service;

/**
 * Códigos de permiso (tabla permissions, migración V3). Se usan como authorities de Spring Security:
 * {@code @PreAuthorize("hasAuthority('PRODUCT_WRITE')")}.
 */
public final class Permissions {
    private Permissions() {}

    public static final String STORE_SETTINGS = "STORE_SETTINGS";
    public static final String USER_MANAGE = "USER_MANAGE";
    public static final String USER_MANAGE_PRIVILEGED = "USER_MANAGE_PRIVILEGED";
    public static final String AUDIT_READ = "AUDIT_READ";
    public static final String CATALOG_READ = "CATALOG_READ";
    public static final String CATEGORY_WRITE = "CATEGORY_WRITE";
    public static final String PRODUCT_WRITE = "PRODUCT_WRITE";
    public static final String MEDIA_WRITE = "MEDIA_WRITE";
    public static final String INVENTORY_READ = "INVENTORY_READ";
    public static final String INVENTORY_WRITE = "INVENTORY_WRITE";
    public static final String ORDER_READ = "ORDER_READ";
    public static final String ORDER_WRITE = "ORDER_WRITE";
}
