package com.silverstore.product.repository;

import com.silverstore.product.entity.Product;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @EntityGraph(attributePaths = "category")
    Optional<Product> findByIdAndStoreId(Long id, Long storeId);

    @EntityGraph(attributePaths = "category")
    Optional<Product> findByStoreIdAndSlug(Long storeId, String slug);

    boolean existsByStoreIdAndSku(Long storeId, String sku);

    boolean existsByStoreIdAndSlug(Long storeId, String slug);

    long countByStoreIdAndActiveTrue(Long storeId);

    String SEARCH_TEXT = """
            (lower(p.name) like :q escape '\\'
             or lower(p.sku) like :q escape '\\'
             or exists (select 1 from ProductVariant v where v.product = p and lower(v.sku) like :q escape '\\'))
            """;

    @EntityGraph(attributePaths = "category")
    @Query(value = "select p from Product p where p.storeId = :storeId"
            + " and (:categoryId is null or p.category.id = :categoryId)"
            + " and (:active is null or p.active = :active)"
            + " and " + SEARCH_TEXT,
            countQuery = "select count(p) from Product p where p.storeId = :storeId"
                    + " and (:categoryId is null or p.category.id = :categoryId)"
                    + " and (:active is null or p.active = :active)"
                    + " and " + SEARCH_TEXT)
    Page<Product> adminSearch(@Param("storeId") Long storeId, @Param("q") String q,
                              @Param("categoryId") Long categoryId, @Param("active") Boolean active,
                              Pageable pageable);

    /** Catálogo público: producto y categoría activos. */
    @EntityGraph(attributePaths = "category")
    @Query(value = "select p from Product p where p.storeId = :storeId and p.active = true"
            + " and p.category.active = true"
            + " and (:categoryId is null or p.category.id = :categoryId)"
            + " and (:material is null or p.material = :material)"
            + " and (:featured is null or p.featured = :featured)"
            + " and " + SEARCH_TEXT,
            countQuery = "select count(p) from Product p where p.storeId = :storeId and p.active = true"
                    + " and p.category.active = true"
                    + " and (:categoryId is null or p.category.id = :categoryId)"
                    + " and (:material is null or p.material = :material)"
                    + " and (:featured is null or p.featured = :featured)"
                    + " and " + SEARCH_TEXT)
    Page<Product> publicSearch(@Param("storeId") Long storeId, @Param("q") String q,
                               @Param("categoryId") Long categoryId, @Param("material") String material,
                               @Param("featured") Boolean featured, Pageable pageable);

    @Query("""
            select distinct p.material from Product p
            where p.storeId = :storeId and p.active = true and p.material is not null
            order by p.material
            """)
    List<String> findMaterials(@Param("storeId") Long storeId);

    @EntityGraph(attributePaths = "category")
    List<Product> findAllByStoreIdOrderBySkuAsc(Long storeId);

    /** Productos visibles en la tienda, para el sitemap. */
    @Query("""
            select p from Product p
            where p.storeId = :storeId and p.active = true and p.category.active = true
            order by p.updatedAt desc
            """)
    List<Product> findPublished(@Param("storeId") Long storeId);
}
