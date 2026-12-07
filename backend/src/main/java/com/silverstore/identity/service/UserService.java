package com.silverstore.identity.service;

import com.silverstore.audit.service.AuditService;
import com.silverstore.common.exception.BusinessException;
import com.silverstore.common.exception.NotFoundException;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.identity.dto.IdentityDtos.CreateUserRequest;
import com.silverstore.identity.dto.IdentityDtos.ResetPasswordRequest;
import com.silverstore.identity.dto.IdentityDtos.RoleResponse;
import com.silverstore.identity.dto.IdentityDtos.UpdateUserRequest;
import com.silverstore.identity.dto.IdentityDtos.UserResponse;
import com.silverstore.identity.entity.Role;
import com.silverstore.identity.entity.User;
import com.silverstore.identity.repository.RoleRepository;
import com.silverstore.identity.repository.UserRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;

    public UserService(UserRepository users, RoleRepository roles, PasswordEncoder passwordEncoder,
                       AuditService audit) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list(AuthenticatedUser actor) {
        return users.findAllByStoreIdOrderByFullNameAsc(actor.storeId()).stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> roles() {
        return roles.findAllByOrderByIdAsc().stream().map(RoleResponse::from).toList();
    }

    @Transactional
    public UserResponse create(AuthenticatedUser actor, CreateUserRequest req) {
        if (users.existsByStoreIdAndUsernameIgnoreCase(actor.storeId(), req.username())) {
            throw new BusinessException("USERNAME_TAKEN", "El nombre de usuario ya existe");
        }
        if (users.existsByStoreIdAndEmailIgnoreCase(actor.storeId(), req.email())) {
            throw new BusinessException("EMAIL_TAKEN", "El correo ya está registrado");
        }
        Set<Role> newRoles = resolveRoles(actor, req.roles());
        User user = new User(actor.storeId(), req.username().trim(), req.email().trim().toLowerCase(),
                passwordEncoder.encode(req.password()), req.fullName().trim());
        user.getRoles().addAll(newRoles);
        users.save(user);
        audit.record(actor, "USER_CREATED", "USER", user.getId(),
                Map.of("username", user.getUsername(), "roles", req.roles()));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse update(AuthenticatedUser actor, Long userId, UpdateUserRequest req) {
        User user = find(actor, userId);
        guardPrivilegedTarget(actor, user);
        Set<Role> newRoles = resolveRoles(actor, req.roles());

        if (user.getId().equals(actor.id()) && !req.active()) {
            throw new BusinessException("SELF_DEACTIVATION", "No puedes desactivar tu propia cuenta");
        }
        boolean wasOwner = user.isActive() && user.hasRole(Role.OWNER);
        boolean remainsOwner = req.active() && newRoles.stream().anyMatch(r -> Role.OWNER.equals(r.getName()));
        if (wasOwner && !remainsOwner && users.countActiveOwners(actor.storeId()) <= 1) {
            throw new BusinessException("LAST_OWNER", "La tienda debe conservar al menos un propietario activo");
        }

        user.setEmail(req.email().trim().toLowerCase());
        user.setFullName(req.fullName().trim());
        user.setActive(req.active());
        user.getRoles().clear();
        user.getRoles().addAll(newRoles);
        audit.record(actor, "USER_UPDATED", "USER", user.getId(),
                Map.of("active", req.active(), "roles", req.roles()));
        return UserResponse.from(user);
    }

    @Transactional
    public void resetPassword(AuthenticatedUser actor, Long userId, ResetPasswordRequest req) {
        User user = find(actor, userId);
        guardPrivilegedTarget(actor, user);
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.unlock();
        audit.record(actor, "USER_PASSWORD_RESET", "USER", user.getId(), Map.of());
    }

    @Transactional
    public UserResponse unlock(AuthenticatedUser actor, Long userId) {
        User user = find(actor, userId);
        user.unlock();
        audit.record(actor, "USER_UNLOCKED", "USER", user.getId(), Map.of());
        return UserResponse.from(user);
    }

    private User find(AuthenticatedUser actor, Long userId) {
        return users.findByIdAndStoreId(userId, actor.storeId())
                .orElseThrow(() -> new NotFoundException("Usuario", userId));
    }

    /** Sólo quien tiene USER_MANAGE_PRIVILEGED (propietario) puede tocar cuentas OWNER/MANAGER. */
    private void guardPrivilegedTarget(AuthenticatedUser actor, User target) {
        boolean privilegedTarget = target.getRoles().stream().anyMatch(Role::isPrivileged);
        if (privilegedTarget && !actor.can(Permissions.USER_MANAGE_PRIVILEGED)) {
            throw new AccessDeniedException("No puedes modificar cuentas de propietario o gerente");
        }
    }

    private Set<Role> resolveRoles(AuthenticatedUser actor, Set<String> names) {
        List<Role> found = roles.findByNameIn(names);
        if (found.size() != names.size()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "UNKNOWN_ROLE", "Rol inexistente");
        }
        if (found.stream().anyMatch(Role::isPrivileged) && !actor.can(Permissions.USER_MANAGE_PRIVILEGED)) {
            throw new AccessDeniedException("Sólo el propietario puede asignar los roles OWNER y MANAGER");
        }
        return new HashSet<>(found);
    }
}
