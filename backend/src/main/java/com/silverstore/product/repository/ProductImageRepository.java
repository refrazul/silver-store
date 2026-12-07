package com.silverstore.product.repository;

import com.silverstore.product.entity.ProductImage;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    List<ProductImage> findByProductIdOrderByPositionAscIdAsc(Long productId);

    @Query("""
            select i from ProductImage i where i.storeId = :storeId and i.productId in :productIds
            order by i.productId, i.primary desc, i.position, i.id
            """)
    List<ProductImage> findForProducts(@Param("storeId") Long storeId, @Param("productIds") Collection<Long> productIds);

    Optional<ProductImage> findByIdAndProductIdAndStoreId(Long id, Long productId, Long storeId);

    @Query("select coalesce(max(i.position), -1) from ProductImage i where i.productId = :productId")
    int maxPosition(@Param("productId") Long productId);
}
