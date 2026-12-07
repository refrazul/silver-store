package com.silverstore.common.security;

import com.silverstore.common.config.AppProperties;
import com.silverstore.identity.entity.User;
import java.time.Instant;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

    public static final String ISSUER = "silver-store";
    public static final String CLAIM_STORE = "store";

    private final JwtEncoder encoder;
    private final AppProperties.Security config;

    public TokenService(JwtEncoder encoder, AppProperties props) {
        this.encoder = encoder;
        this.config = props.security();
    }

    public IssuedToken issue(User user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(config.tokenTtl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(user.getId()))
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(CLAIM_STORE, user.getStoreId())
                .claim("username", user.getUsername())
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new IssuedToken(token, expiresAt);
    }

    public ResponseCookie sessionCookie(IssuedToken token) {
        return ResponseCookie.from(config.cookieName(), token.value())
                .httpOnly(true)
                .secure(config.cookieSecure())
                .sameSite("Strict")
                .path("/")
                .maxAge(config.tokenTtl())
                .build();
    }

    public ResponseCookie clearCookie() {
        return ResponseCookie.from(config.cookieName(), "")
                .httpOnly(true)
                .secure(config.cookieSecure())
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();
    }

    public record IssuedToken(String value, Instant expiresAt) {}
}
