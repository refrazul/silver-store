package com.silverstore.order;

import static com.silverstore.order.entity.OrderStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OrderStatusTest {

    @Test
    void happyPath() {
        assertThat(PENDING.canTransitionTo(CONFIRMED)).isTrue();
        assertThat(CONFIRMED.canTransitionTo(PREPARING)).isTrue();
        assertThat(PREPARING.canTransitionTo(READY)).isTrue();
        assertThat(READY.canTransitionTo(COMPLETED)).isTrue();
    }

    @Test
    void pendingCannotBeCompletedWithoutReservation() {
        assertThat(PENDING.canTransitionTo(COMPLETED)).isFalse();
        assertThat(PENDING.canTransitionTo(READY)).isFalse();
    }

    @Test
    void finalStatesAreTerminal() {
        for (var s : new com.silverstore.order.entity.OrderStatus[]{COMPLETED, CANCELLED, EXPIRED}) {
            for (var t : values()) assertThat(s.canTransitionTo(t)).isFalse();
        }
    }

    @Test
    void onlyConfirmedStatesHoldReservations() {
        assertThat(PENDING.holdsReservation()).isFalse();
        assertThat(CONFIRMED.holdsReservation()).isTrue();
        assertThat(READY.holdsReservation()).isTrue();
        assertThat(COMPLETED.holdsReservation()).isFalse();
    }
}
