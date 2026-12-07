package com.silverstore.identity.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "permissions")
public class Permission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String code;
    private String description;

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getDescription() { return description; }
}
