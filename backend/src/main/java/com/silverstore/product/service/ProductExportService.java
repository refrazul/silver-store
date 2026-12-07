package com.silverstore.product.service;

import com.silverstore.inventory.dto.InventoryDtos.StockLevel;
import com.silverstore.inventory.service.InventoryService;
import com.silverstore.product.entity.Product;
import com.silverstore.product.entity.ProductVariant;
import com.silverstore.product.repository.ProductRepository;
import com.silverstore.product.repository.ProductVariantRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Exporta el catálogo (una fila por variante) en CSV compatible con Excel. */
@Service
public class ProductExportService {

    private static final String HEADER = "codigo_producto,producto,categoria,material,acabado,proveedor,peso_g,"
            + "precio_base,activo,sku_variante,variante,talla,modelo,acabado_variante,precio_variante,"
            + "existencia,reservado,disponible";

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final InventoryService inventory;

    public ProductExportService(ProductRepository products, ProductVariantRepository variants,
                                InventoryService inventory) {
        this.products = products;
        this.variants = variants;
        this.inventory = inventory;
    }

    @Transactional(readOnly = true)
    public String exportCsv(Long storeId) {
        List<Product> all = products.findAllByStoreIdOrderBySkuAsc(storeId);
        Map<Long, List<ProductVariant>> byProduct = all.isEmpty() ? Map.of()
                : variants.findByProducts(storeId, all.stream().map(Product::getId).toList()).stream()
                        .collect(Collectors.groupingBy(v -> v.getProduct().getId()));
        Map<Long, StockLevel> stock = inventory.stockLevels(storeId,
                byProduct.values().stream().flatMap(List::stream).map(ProductVariant::getId).toList());

        StringBuilder sb = new StringBuilder("﻿").append(HEADER).append("\r\n");
        for (Product p : all) {
            List<ProductVariant> vs = byProduct.getOrDefault(p.getId(), List.of());
            if (vs.isEmpty()) {
                row(sb, p, null, StockLevel.EMPTY);
            }
            for (ProductVariant v : vs) {
                row(sb, p, v, stock.getOrDefault(v.getId(), StockLevel.EMPTY));
            }
        }
        return sb.toString();
    }

    private static void row(StringBuilder sb, Product p, ProductVariant v, StockLevel s) {
        Object[] cells = {p.getSku(), p.getName(), p.getCategory().getName(), p.getMaterial(), p.getFinish(),
                p.getSupplier(), p.getWeightGrams(), p.getBasePrice(), p.isActive() ? "si" : "no",
                v == null ? null : v.getSku(), v == null ? null : v.getVariantName(), v == null ? null : v.getSize(),
                v == null ? null : v.getModel(), v == null ? null : v.getFinish(), v == null ? null : v.getPrice(),
                s.onHand(), s.reserved(), s.available()};
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(cells[i]));
        }
        sb.append("\r\n");
    }

    /** Escapa comillas y neutraliza fórmulas (inyección CSV). */
    static String escape(Object value) {
        if (value == null) return "";
        String s = value.toString();
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0 && !(value instanceof Number)) s = "'" + s;
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            s = "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
