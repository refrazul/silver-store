package com.silverstore.audit.controller;

import com.silverstore.audit.entity.AuditLog;
import com.silverstore.audit.repository.AuditLogRepository;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.common.web.PageResponse;
import com.silverstore.common.web.Pages;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/audit")
@PreAuthorize("hasAuthority('AUDIT_READ')")
public class AuditController {

    private final AuditLogRepository repository;

    public AuditController(AuditLogRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public PageResponse<AuditLog> list(@AuthenticationPrincipal AuthenticatedUser user,
                                       @RequestParam(required = false) String entityType,
                                       @RequestParam(required = false) Long entityId,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "50") int size) {
        return PageResponse.of(repository.search(user.storeId(), entityType, entityId,
                Pages.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))), a -> a);
    }
}
