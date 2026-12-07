package com.silverstore.order.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "customers")
public class Customer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "store_id", nullable = false, updatable = false)
    private Long storeId;
    @Column(name = "full_name")
    private String fullName;
    private String phone;
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected Customer() {}

    public Customer(Long storeId, String fullName, String phone) {
        this.storeId = storeId;
        this.fullName = fullName;
        this.phone = phone;
    }

    public Long getId() { return id; }
    public Long getStoreId() { return storeId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
}
