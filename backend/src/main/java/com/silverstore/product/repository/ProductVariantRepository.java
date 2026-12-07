package com.silverstore.product.repository;

import com.silverstore.product.entity.ProductVariant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    List<ProductVariant> findByProductIdOrderByIdAsc(Long productId);

    @Query("select v from ProductVariant v where v.storeId = :storeId and v.product.id in :productIds order by v.id")
    List<ProductVariant> findByProducts(@Param("storeId") Long storeId, @Param("productIds") Collection<Long> productIds);

    @EntityGraph(attributePaths = {"product", "product.category"})
    @Query("select v from ProductVariant v where v.storeId = :storeId and v.id in :ids")
    List<ProductVariant> findWithProduct(@Param("storeId") Long storeId, @Param("ids") Collection<Long> ids);

    @EntityGraph(attributePaths = "product")
    Optional<ProductVariant> findByIdAndStoreId(Long id, Long storeId);

    boolean existsByStoreIdAndSku(Long storeId, String sku);

    long countByStoreIdAndActiveTrue(Long storeId);

    @Query(value = "select exists(select 1 from order_items where variant_id = :variantId)", nativeQuery = true)
    boolean isReferencedByOrders(@Param("variantId") Long variantId);
}
