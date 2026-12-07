package com.silverstore.identity.service;

import com.silverstore.audit.service.AuditService;
import com.silverstore.common.config.AppProperties;
import com.silverstore.common.exception.BusinessException;
import com.silverstore.common.exception.NotFoundException;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.common.security.TokenService;
import com.silverstore.identity.dto.IdentityDtos.ChangePasswordRequest;
import com.silverstore.identity.dto.IdentityDtos.LoginRequest;
import com.silverstore.identity.dto.IdentityDtos.MeResponse;
import com.silverstore.identity.entity.Role;
import com.silverstore.identity.entity.User;
import com.silverstore.identity.repository.UserRepository;
import com.silverstore.store.service.StoreContext;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String GENERIC_ERROR = "Usuario o contraseña incorrectos";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final StoreContext storeContext;
    private final AuditService audit;
    private final AppProperties.Security config;
    /** Hash ficticio para igualar tiempos de respuesta cuando el usuario no existe. */
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokens,
                       StoreContext storeContext, AuditService audit, AppProperties props) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.storeContext = storeContext;
        this.audit = audit;
        this.config = props.security();
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    /** Los intentos fallidos se confirman aunque se lance la excepción (noRollbackFor). */
    @Transactional(noRollbackFor = AuthenticationFailedException.class)
    public LoginResult login(LoginRequest req) {
        Long storeId = storeContext.publicStoreId();
        Instant now = Instant.now();
        Optional<User> found = users.findByLogin(storeId, req.login().trim());
        if (found.isEmpty()) {
            passwordEncoder.matches(req.password(), dummyHash);
            throw new AuthenticationFailedException(GENERIC_ERROR);
        }
        User user = found.get();
        if (!user.isActive()) {
            throw new AuthenticationFailedException(GENERIC_ERROR);
        }
        if (user.isLocked(now)) {
            throw new AuthenticationFailedException("Cuenta bloqueada temporalmente por intentos fallidos");
        }
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            user.registerFailedLogin(config.maxFailedLogins(), now.plus(config.lockDuration()));
            audit.record(storeId, user.getId(), "LOGIN_FAILED", "USER", user.getId(), null);
            throw new AuthenticationFailedException(GENERIC_ERROR);
        }
        user.registerSuccessfulLogin(now);
        audit.record(storeId, user.getId(), "LOGIN", "USER", user.getId(), null);
        return new LoginResult(toMe(user), tokens.issue(user));
    }

    @Transactional(readOnly = true)
    public MeResponse me(AuthenticatedUser principal) {
        User user = users.findByIdAndStoreId(principal.id(), principal.storeId())
                .orElseThrow(() -> new NotFoundException("Usuario", principal.id()));
        return toMe(user);
    }

    @Transactional
    public void changePassword(AuthenticatedUser principal, ChangePasswordRequest req) {
        User user = users.findByIdAndStoreId(principal.id(), principal.storeId())
                .orElseThrow(() -> new NotFoundException("Usuario", principal.id()));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PASSWORD", "La contraseña actual no es correcta");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        audit.record(principal, "PASSWORD_CHANGED", "USER", user.getId(), Map.of());
    }

    private MeResponse toMe(User user) {
        return new MeResponse(user.getId(), user.getUsername(), user.getEmail(), user.getFullName(),
                user.getRoles().stream().map(Role::getName).sorted().toList(),
                users.findPermissionCodes(user.getId()), user.getStoreId());
    }

    public record LoginResult(MeResponse user, TokenService.IssuedToken token) {}
}
