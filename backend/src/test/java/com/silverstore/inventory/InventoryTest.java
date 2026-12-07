package com.silverstore.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.silverstore.inventory.entity.Inventory;
import com.silverstore.inventory.exception.InsufficientStockException;
import org.junit.jupiter.api.Test;

class InventoryTest {

    private Inventory stock(int onHand) {
        Inventory i = new Inventory(1L, 10L);
        if (onHand > 0) i.receive(onHand);
        return i;
    }

    @Test
    void availableIsOnHandMinusReserved() {
        Inventory i = stock(7);
        i.reserve(3);
        assertThat(i.getQuantityOnHand()).isEqualTo(7);
        assertThat(i.getQuantityReserved()).isEqualTo(3);
        assertThat(i.available()).isEqualTo(4);
    }

    @Test
    void cannotReserveMoreThanAvailable() {
        Inventory i = stock(2);
        i.reserve(2);
        assertThatThrownBy(() -> i.reserve(1)).isInstanceOf(InsufficientStockException.class);
    }

    @Test
    void directDispatchCannotTakeReservedUnits() {
        Inventory i = stock(3);
        i.reserve(2);
        assertThatThrownBy(() -> i.dispatch(2)).isInstanceOf(InsufficientStockException.class);
        i.dispatch(1);
        assertThat(i.getQuantityOnHand()).isEqualTo(2);
    }

    @Test
    void consumingReservationReducesBothQuantities() {
        Inventory i = stock(4);
        i.reserve(3);
        i.consumeReserved(3);
        assertThat(i.getQuantityOnHand()).isEqualTo(1);
        assertThat(i.getQuantityReserved()).isZero();
    }

    @Test
    void releaseReturnsUnitsToAvailable() {
        Inventory i = stock(4);
        i.reserve(4);
        i.release(4);
        assertThat(i.available()).isEqualTo(4);
    }

    @Test
    void quantitiesMustBePositive() {
        Inventory i = stock(1);
        assertThatThrownBy(() -> i.receive(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> i.dispatch(-1)).isInstanceOf(IllegalArgumentException.class);
    }
}
