package com.silverstore.common.security;

import com.silverstore.identity.entity.User;
import com.silverstore.identity.repository.UserRepository;
import java.time.Instant;
import java.util.Set;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

/**
 * Convierte el JWT en un {@link UserAuthentication}. Revalida contra la base en cada petición, de modo que
 * desactivar o bloquear un usuario, o cambiar sus roles, surte efecto de inmediato.
 */
@Component
public class JwtUserConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository users;

    public JwtUserConverter(UserRepository users) {
        this.users = users;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Long userId;
        try {
            userId = Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException e) {
            throw new InvalidBearerTokenException("Token inválido");
        }
        Long storeId = ((Number) jwt.getClaim(TokenService.CLAIM_STORE)).longValue();
        User user = users.findById(userId)
                .filter(u -> u.getStoreId().equals(storeId))
                .filter(User::isActive)
                .filter(u -> !u.isLocked(Instant.now()))
                .orElseThrow(() -> new InvalidBearerTokenException("Sesión no válida"));
        Set<String> permissions = users.findPermissionCodes(user.getId());
        return new UserAuthentication(
                new AuthenticatedUser(user.getId(), user.getStoreId(), user.getUsername(), user.getFullName(),
                        Set.copyOf(permissions)),
                jwt);
    }
}
