package com.silverstore.order.repository;

import com.silverstore.order.entity.CustomerOrder;
import com.silverstore.order.entity.OrderStatus;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {

    @EntityGraph(attributePaths = {"customer", "items"})
    Optional<CustomerOrder> findByIdAndStoreId(Long id, Long storeId);

    boolean existsByStoreIdAndOrderNumber(Long storeId, String orderNumber);

    long countByStoreIdAndStatus(Long storeId, OrderStatus status);

    @EntityGraph(attributePaths = "customer")
    @Query(value = """
            select o from CustomerOrder o left join o.customer c
            where o.storeId = :storeId
              and (:status is null or o.status = :status)
              and (lower(o.orderNumber) like :q escape '\\'
                   or lower(coalesce(c.fullName, '')) like :q escape '\\'
                   or coalesce(c.phone, '') like :q escape '\\')
            """,
            countQuery = """
            select count(o) from CustomerOrder o left join o.customer c
            where o.storeId = :storeId
              and (:status is null or o.status = :status)
              and (lower(o.orderNumber) like :q escape '\\'
                   or lower(coalesce(c.fullName, '')) like :q escape '\\'
                   or coalesce(c.phone, '') like :q escape '\\')
            """)
    Page<CustomerOrder> search(@Param("storeId") Long storeId, @Param("status") OrderStatus status,
                               @Param("q") String q, Pageable pageable);

    /** Las solicitudes pendientes no reservan inventario, por eso expirarlas no requiere liberar nada. */
    @Modifying
    @Query("""
            update CustomerOrder o set o.status = com.silverstore.order.entity.OrderStatus.EXPIRED,
                   o.updatedAt = :now
            where o.status = com.silverstore.order.entity.OrderStatus.PENDING and o.createdAt < :cutoff
            """)
    int expirePending(@Param("cutoff") Instant cutoff, @Param("now") Instant now);
}
