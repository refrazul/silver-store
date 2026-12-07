package com.silverstore.store.service;

import com.silverstore.common.config.AppProperties;
import com.silverstore.identity.entity.Role;
import com.silverstore.identity.entity.User;
import com.silverstore.identity.repository.RoleRepository;
import com.silverstore.identity.repository.UserRepository;
import com.silverstore.store.entity.Store;
import com.silverstore.store.repository.StoreRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Crea la tienda y el usuario propietario la primera vez que arranca el sistema. */
@Component
public class StoreBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StoreBootstrap.class);
    private static final String DEFAULT_DEV_PASSWORD = "ChangeMe-2026!";

    private final StoreRepository stores;
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties props;

    public StoreBootstrap(StoreRepository stores, UserRepository users, RoleRepository roles,
                          PasswordEncoder passwordEncoder, AppProperties props) {
        this.stores = stores;
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppProperties.Store cfg = props.store();
        Store store = stores.findBySlug(cfg.defaultSlug()).orElseGet(() -> {
            log.info("Creando tienda inicial '{}'", cfg.defaultSlug());
            String whatsapp = cfg.defaultWhatsapp() == null || cfg.defaultWhatsapp().isBlank()
                    ? null : cfg.defaultWhatsapp();
            return stores.save(new Store(cfg.defaultName(), cfg.defaultSlug(), whatsapp));
        });

        if (users.countByStoreId(store.getId()) == 0) {
            AppProperties.Bootstrap b = props.bootstrap();
            User owner = new User(store.getId(), b.ownerUsername(), b.ownerEmail(),
                    passwordEncoder.encode(b.ownerPassword()), b.ownerFullName());
            owner.getRoles().add(roles.findByName(Role.OWNER).orElseThrow());
            users.save(owner);
            log.warn("Usuario propietario '{}' creado. Cambia la contraseña en el primer inicio de sesión.",
                    b.ownerUsername());
            if (DEFAULT_DEV_PASSWORD.equals(b.ownerPassword())) {
                log.warn("¡Se está usando la contraseña de desarrollo! Define BOOTSTRAP_OWNER_PASSWORD en producción.");
            }
        }
    }
}
