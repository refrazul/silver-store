package com.silverstore.common.security;

import java.util.Set;

/** Usuario autenticado en la petición actual. Los permisos se leen de la base en cada petición. */
public record AuthenticatedUser(Long id, Long storeId, String username, String fullName, Set<String> permissions) {
    public boolean can(String permission) {
        return permissions.contains(permission);
    }
}
