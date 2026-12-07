package com.silverstore.order.repository;

import com.silverstore.order.entity.Customer;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findFirstByStoreIdAndPhoneOrderByIdAsc(Long storeId, String phone);
}
