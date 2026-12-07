package com.silverstore.inventory.repository;

import com.silverstore.inventory.dto.InventoryDtos.MovementResponse;
import com.silverstore.inventory.entity.InventoryMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {

    boolean existsByVariantId(Long variantId);

    @Query(value = """
            select new com.silverstore.inventory.dto.InventoryDtos$MovementResponse(
                m.id, m.variantId, v.sku, p.name, v.variantName, m.movementType, m.quantity, m.balanceAfter,
                m.reason, m.referenceType, m.referenceId, u.fullName, m.createdAt)
            from InventoryMovement m
                join ProductVariant v on v.id = m.variantId
                join v.product p
                left join User u on u.id = m.userId
            where m.storeId = :storeId and (:variantId is null or m.variantId = :variantId)
            order by m.createdAt desc, m.id desc
            """,
            countQuery = """
            select count(m) from InventoryMovement m
            where m.storeId = :storeId and (:variantId is null or m.variantId = :variantId)
            """)
    Page<MovementResponse> history(@Param("storeId") Long storeId, @Param("variantId") Long variantId,
                                   Pageable pageable);
}
