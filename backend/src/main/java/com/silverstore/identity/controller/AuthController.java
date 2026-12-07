package com.silverstore.identity.controller;

import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.common.security.TokenService;
import com.silverstore.identity.dto.IdentityDtos.ChangePasswordRequest;
import com.silverstore.identity.dto.IdentityDtos.LoginRequest;
import com.silverstore.identity.dto.IdentityDtos.LoginResponse;
import com.silverstore.identity.dto.IdentityDtos.MeResponse;
import com.silverstore.identity.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService auth;
    private final TokenService tokens;

    public AuthController(AuthService auth, TokenService tokens) {
        this.auth = auth;
        this.tokens = tokens;
    }

    /** Emite la cookie httpOnly de sesión. El token también se devuelve para clientes API (Swagger, pruebas). */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        AuthService.LoginResult result = auth.login(req);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, tokens.sessionCookie(result.token()).toString())
                .body(new LoginResponse(result.user(), result.token().value(), result.token().expiresAt()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, tokens.clearCookie().toString())
                .build();
    }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal AuthenticatedUser user) {
        return auth.me(user);
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal AuthenticatedUser user,
                                               @Valid @RequestBody ChangePasswordRequest req) {
        auth.changePassword(user, req);
        return ResponseEntity.noContent().build();
    }
}
