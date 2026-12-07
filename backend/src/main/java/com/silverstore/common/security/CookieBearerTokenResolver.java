package com.silverstore.common.security;

import com.silverstore.common.config.AppProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.stereotype.Component;

/**
 * Obtiene el token de la cookie httpOnly de sesión o, para clientes API, del encabezado Authorization.
 * Sólo se resuelve en rutas protegidas: una cookie vencida nunca bloquea el catálogo público.
 */
@Component
public class CookieBearerTokenResolver implements BearerTokenResolver {

    private final DefaultBearerTokenResolver headerResolver = new DefaultBearerTokenResolver();
    private final String cookieName;

    public CookieBearerTokenResolver(AppProperties props) {
        this.cookieName = props.security().cookieName();
    }

    @Override
    public String resolve(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean protectedPath = path.startsWith("/api/v1/admin/") || path.equals("/api/v1/auth/me")
                || path.equals("/api/v1/auth/password");
        if (!protectedPath) return null;

        String header = headerResolver.resolve(request);
        if (header != null) return header;
        if (request.getCookies() == null) return null;
        for (Cookie cookie : request.getCookies()) {
            if (cookieName.equals(cookie.getName()) && !cookie.getValue().isBlank()) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
