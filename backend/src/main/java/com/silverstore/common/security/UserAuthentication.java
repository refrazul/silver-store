package com.silverstore.common.security;

import java.util.stream.Collectors;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

public class UserAuthentication extends AbstractAuthenticationToken {

    private final AuthenticatedUser user;
    private final Jwt jwt;

    public UserAuthentication(AuthenticatedUser user, Jwt jwt) {
        super(user.permissions().stream().map(SimpleGrantedAuthority::new).collect(Collectors.toSet()));
        this.user = user;
        this.jwt = jwt;
        setAuthenticated(true);
    }

    @Override public Object getCredentials() { return jwt; }
    @Override public AuthenticatedUser getPrincipal() { return user; }
    @Override public String getName() { return user.username(); }
}
