package com.silverstore.audit.service;

import com.silverstore.audit.entity.AuditLog;
import com.silverstore.audit.repository.AuditLogRepository;
import com.silverstore.common.security.AuthenticatedUser;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registro de acciones administrativas sensibles. Participa en la transacción del llamador:
 * si la operación se revierte, su registro de auditoría también.
 */
@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuthenticatedUser actor, String action, String entityType, Long entityId,
                       Map<String, ?> details) {
        record(actor.storeId(), actor.id(), action, entityType, entityId, details);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    @SuppressWarnings("unchecked")
    public void record(Long storeId, Long userId, String action, String entityType, Long entityId,
                       Map<String, ?> details) {
        repository.save(new AuditLog(storeId, userId, action, entityType, entityId,
                details == null ? null : (Map<String, Object>) details));
    }
}
