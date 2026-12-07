package com.silverstore.order.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Línea de pedido con nombre, variante, SKU y precio congelados al momento de la solicitud. */
@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "store_id", nullable = false, updatable = false)
    private Long storeId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", updatable = false)
    private CustomerOrder order;
    @Column(name = "variant_id")
    private Long variantId;
    @Column(name = "product_name")
    private String productName;
    @Column(name = "variant_description")
    private String variantDescription;
    private String sku;
    private int quantity;
    @Column(name = "unit_price")
    private BigDecimal unitPrice;
    @Column(name = "line_total")
    private BigDecimal lineTotal;

    protected OrderItem() {}

    public OrderItem(CustomerOrder order, Long variantId, String productName, String variantDescription, String sku,
                     int quantity, BigDecimal unitPrice) {
        this.storeId = order.getStoreId();
        this.order = order;
        this.variantId = variantId;
        this.productName = productName;
        this.variantDescription = variantDescription;
        this.sku = sku;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getId() { return id; }
    public Long getVariantId() { return variantId; }
    public String getProductName() { return productName; }
    public String getVariantDescription() { return variantDescription; }
    public String getSku() { return sku; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getLineTotal() { return lineTotal; }
}
