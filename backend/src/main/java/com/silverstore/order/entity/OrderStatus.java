package com.silverstore.order.entity;

import java.util.Set;

/**
 * PENDING → CONFIRMED (reserva) → PREPARING → READY → COMPLETED (salida definitiva).
 * PENDING/CONFIRMED/PREPARING/READY → CANCELLED (libera reservas). PENDING → EXPIRED (automático).
 */
public enum OrderStatus {
    PENDING, CONFIRMED, PREPARING, READY, COMPLETED, CANCELLED, EXPIRED;

    public boolean canTransitionTo(OrderStatus target) {
        return switch (target) {
            case CONFIRMED -> this == PENDING;
            case PREPARING -> this == CONFIRMED;
            case READY -> this == CONFIRMED || this == PREPARING;
            case COMPLETED -> this == CONFIRMED || this == PREPARING || this == READY;
            case CANCELLED -> this == PENDING || this == CONFIRMED || this == PREPARING || this == READY;
            case EXPIRED -> this == PENDING;
            case PENDING -> false;
        };
    }

    /** Estados que tienen mercancía reservada. */
    public boolean holdsReservation() {
        return Set.of(CONFIRMED, PREPARING, READY).contains(this);
    }

    public boolean isFinal() {
        return this == COMPLETED || this == CANCELLED || this == EXPIRED;
    }
}
