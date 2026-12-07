package com.silverstore.identity.controller;

import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.identity.dto.IdentityDtos.CreateUserRequest;
import com.silverstore.identity.dto.IdentityDtos.ResetPasswordRequest;
import com.silverstore.identity.dto.IdentityDtos.RoleResponse;
import com.silverstore.identity.dto.IdentityDtos.UpdateUserRequest;
import com.silverstore.identity.dto.IdentityDtos.UserResponse;
import com.silverstore.identity.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAuthority('USER_MANAGE')")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping("/users")
    public List<UserResponse> list(@AuthenticationPrincipal AuthenticatedUser actor) {
        return service.list(actor);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@AuthenticationPrincipal AuthenticatedUser actor,
                               @Valid @RequestBody CreateUserRequest req) {
        return service.create(actor, req);
    }

    @PutMapping("/users/{id}")
    public UserResponse update(@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable Long id,
                               @Valid @RequestBody UpdateUserRequest req) {
        return service.update(actor, id, req);
    }

    @PostMapping("/users/{id}/reset-password")
    public ResponseEntity<Void> resetPassword(@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable Long id,
                                              @Valid @RequestBody ResetPasswordRequest req) {
        service.resetPassword(actor, id, req);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/users/{id}/unlock")
    public UserResponse unlock(@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable Long id) {
        return service.unlock(actor, id);
    }

    @GetMapping("/roles")
    public List<RoleResponse> roles() {
        return service.roles();
    }
}
