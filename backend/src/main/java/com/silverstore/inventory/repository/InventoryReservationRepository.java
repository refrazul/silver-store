package com.silverstore.inventory.repository;

import com.silverstore.inventory.entity.InventoryReservation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, Long> {
    List<InventoryReservation> findByStoreIdAndOrderIdAndStatus(Long storeId, Long orderId,
                                                                InventoryReservation.Status status);
}
