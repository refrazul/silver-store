package com.silverstore.order.service;

import com.silverstore.common.config.AppProperties;
import com.silverstore.order.repository.CustomerOrderRepository;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Marca como EXPIRED las solicitudes que nadie confirmó dentro del plazo configurado. */
@Component
public class OrderExpirationJob {

    private static final Logger log = LoggerFactory.getLogger(OrderExpirationJob.class);

    private final CustomerOrderRepository orders;
    private final Duration maxAge;

    public OrderExpirationJob(CustomerOrderRepository orders, AppProperties props) {
        this.orders = orders;
        this.maxAge = Duration.ofHours(props.orders().pendingExpirationHours());
    }

    @Scheduled(cron = "0 15 * * * *")
    @Transactional
    public void expire() {
        Instant now = Instant.now();
        int expired = orders.expirePending(now.minus(maxAge), now);
        if (expired > 0) log.info("{} solicitud(es) pendientes expiradas", expired);
    }
}
