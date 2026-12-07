package com.silverstore.identity.dto;

import com.silverstore.identity.entity.Role;
import com.silverstore.identity.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class IdentityDtos {
    private IdentityDtos() {}

    public record LoginRequest(@NotBlank @Size(max = 150) String login,
                               @NotBlank @Size(max = 200) String password) {}

    public record ChangePasswordRequest(@NotBlank String currentPassword,
                                        @NotBlank @Size(min = 10, max = 200) String newPassword) {}

    public record MeResponse(Long id, String username, String email, String fullName,
                             List<String> roles, Set<String> permissions, Long storeId) {}

    public record LoginResponse(MeResponse user, String accessToken, Instant expiresAt) {}

    public record UserResponse(Long id, String username, String email, String fullName, boolean active,
                               boolean locked, Instant lastLoginAt, Instant createdAt, List<String> roles) {
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getFullName(), u.isActive(),
                    u.isLocked(Instant.now()), u.getLastLoginAt(), u.getCreatedAt(),
                    u.getRoles().stream().map(Role::getName).sorted().toList());
        }
    }

    public record CreateUserRequest(
            @NotBlank @Size(min = 3, max = 100) @Pattern(regexp = "^[a-zA-Z0-9._-]+$",
                    message = "sólo letras, números, punto, guion y guion bajo") String username,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(min = 10, max = 200) String password,
            @NotEmpty Set<String> roles) {}

    public record UpdateUserRequest(
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(max = 150) String fullName,
            boolean active,
            @NotEmpty Set<String> roles) {}

    public record ResetPasswordRequest(@NotBlank @Size(min = 10, max = 200) String newPassword) {}

    public record RoleResponse(Long id, String name, String description, List<String> permissions) {
        public static RoleResponse from(Role r) {
            return new RoleResponse(r.getId(), r.getName(), r.getDescription(),
                    r.getPermissions().stream().map(p -> p.getCode()).sorted().toList());
        }
    }
}
