package com.silverstore.catalog.repository;

import com.silverstore.catalog.entity.Category;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByStoreIdOrderByNameAsc(Long storeId);

    List<Category> findAllByStoreIdAndActiveTrueOrderByNameAsc(Long storeId);

    Optional<Category> findByIdAndStoreId(Long id, Long storeId);

    Optional<Category> findByStoreIdAndSlug(Long storeId, String slug);

    boolean existsByStoreIdAndSlug(Long storeId, String slug);

    boolean existsByStoreIdAndParentId(Long storeId, Long parentId);

    @Query("select count(p) from Product p where p.category.id = :categoryId")
    long countProducts(@Param("categoryId") Long categoryId);
}
