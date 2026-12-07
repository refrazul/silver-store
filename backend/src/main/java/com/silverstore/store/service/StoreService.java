package com.silverstore.store.service;

import com.silverstore.audit.service.AuditService;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.store.dto.StoreDtos.StoreResponse;
import com.silverstore.store.dto.StoreDtos.UpdateStoreRequest;
import com.silverstore.store.entity.Store;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StoreService {

    private final StoreContext context;
    private final AuditService audit;

    public StoreService(StoreContext context, AuditService audit) {
        this.context = context;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public StoreResponse publicStore() {
        return StoreResponse.from(context.store(context.publicStoreId()));
    }

    @Transactional(readOnly = true)
    public StoreResponse get(AuthenticatedUser user) {
        return StoreResponse.from(context.store(user.storeId()));
    }

    @Transactional
    public StoreResponse update(AuthenticatedUser user, UpdateStoreRequest req) {
        Store store = context.store(user.storeId());
        store.setName(req.name().trim());
        store.setWhatsappNumber(blankToNull(req.whatsappNumber()));
        store.setAddress(blankToNull(req.address()));
        store.setOpeningHours(blankToNull(req.openingHours()));
        store.setMapsUrl(blankToNull(req.mapsUrl()));
        store.setInstagramUrl(blankToNull(req.instagramUrl()));
        store.setLowStockThreshold(req.lowStockThreshold());
        audit.record(user, "STORE_UPDATED", "STORE", store.getId(), Map.of("name", store.getName()));
        return StoreResponse.from(store);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
