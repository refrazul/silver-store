package com.silverstore.store.controller;

import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.store.dto.StoreDtos.StoreResponse;
import com.silverstore.store.dto.StoreDtos.UpdateStoreRequest;
import com.silverstore.store.service.StoreService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class StoreController {

    private final StoreService service;

    public StoreController(StoreService service) {
        this.service = service;
    }

    /** Datos públicos: nombre, WhatsApp, ubicación y horarios. */
    @GetMapping("/store")
    public StoreResponse publicStore() {
        return service.publicStore();
    }

    @GetMapping("/admin/store")
    public StoreResponse get(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.get(user);
    }

    @PutMapping("/admin/store")
    @PreAuthorize("hasAuthority('STORE_SETTINGS')")
    public StoreResponse update(@AuthenticationPrincipal AuthenticatedUser user,
                                @Valid @RequestBody UpdateStoreRequest req) {
        return service.update(user, req);
    }
}
