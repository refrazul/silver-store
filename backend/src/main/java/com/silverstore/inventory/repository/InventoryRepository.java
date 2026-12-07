package com.silverstore.inventory.repository;

import com.silverstore.inventory.dto.InventoryDtos.InventoryResponse;
import com.silverstore.inventory.entity.Inventory;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventory i where i.storeId = :storeId and i.variantId = :variantId")
    Optional<Inventory> findForUpdate(@Param("storeId") Long storeId, @Param("variantId") Long variantId);

    List<Inventory> findByStoreIdAndVariantIdIn(Long storeId, Collection<Long> variantIds);

    @Modifying
    @Query("delete from Inventory i where i.storeId = :storeId and i.variantId = :variantId")
    void deleteByVariant(@Param("storeId") Long storeId, @Param("variantId") Long variantId);

    @Query(value = """
            select new com.silverstore.inventory.dto.InventoryDtos$InventoryResponse(
                v.id, p.id, v.sku, p.name, v.variantName, v.active, p.active, i.quantityOnHand, i.quantityReserved)
            from Inventory i join ProductVariant v on v.id = i.variantId join v.product p
            where i.storeId = :storeId
              and (lower(p.name) like :q escape '\\' or lower(v.sku) like :q escape '\\')
              and (:lowStock = false or (i.quantityOnHand - i.quantityReserved) <= :threshold)
            order by p.name, v.sku
            """,
            countQuery = """
            select count(i) from Inventory i join ProductVariant v on v.id = i.variantId join v.product p
            where i.storeId = :storeId
              and (lower(p.name) like :q escape '\\' or lower(v.sku) like :q escape '\\')
              and (:lowStock = false or (i.quantityOnHand - i.quantityReserved) <= :threshold)
            """)
    Page<InventoryResponse> search(@Param("storeId") Long storeId, @Param("q") String q,
                                   @Param("lowStock") boolean lowStock, @Param("threshold") int threshold,
                                   Pageable pageable);

    @Query("select coalesce(sum(i.quantityOnHand), 0) from Inventory i where i.storeId = :storeId")
    long totalUnits(@Param("storeId") Long storeId);

    @Query("""
            select count(i) from Inventory i join ProductVariant v on v.id = i.variantId
            where i.storeId = :storeId and v.active = true
              and (i.quantityOnHand - i.quantityReserved) <= :threshold
            """)
    long countLowStock(@Param("storeId") Long storeId, @Param("threshold") int threshold);
}
