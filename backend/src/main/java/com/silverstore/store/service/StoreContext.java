package com.silverstore.store.service;

import com.silverstore.common.config.AppProperties;
import com.silverstore.common.exception.NotFoundException;
import com.silverstore.store.entity.Store;
import com.silverstore.store.repository.StoreRepository;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Component;

/**
 * Resuelve la tienda que atiende el catálogo público. Hoy hay una sola tienda; en la versión SaaS
 * se resolverá por dominio o subdominio. Las operaciones administrativas usan el store_id del usuario.
 */
@Component
public class StoreContext {

    private final StoreRepository stores;
    private final String defaultSlug;
    private final AtomicReference<Long> cachedId = new AtomicReference<>();

    public StoreContext(StoreRepository stores, AppProperties props) {
        this.stores = stores;
        this.defaultSlug = props.store().defaultSlug();
    }

    public Long publicStoreId() {
        Long id = cachedId.get();
        if (id == null) {
            id = stores.findBySlug(defaultSlug).map(Store::getId)
                    .orElseThrow(() -> new NotFoundException("Tienda", defaultSlug));
            cachedId.set(id);
        }
        return id;
    }

    public Store store(Long storeId) {
        return stores.findById(storeId).orElseThrow(() -> new NotFoundException("Tienda", storeId));
    }
}
