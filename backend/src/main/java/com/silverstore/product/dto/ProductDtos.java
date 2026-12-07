package com.silverstore.product.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ProductDtos {
    private ProductDtos() {}

    public static final String SKU_REGEX = "^[A-Za-z0-9._-]+$";
    public static final String SLUG_REGEX = "^$|^[a-z0-9]+(-[a-z0-9]+)*$";

    // ---------- Solicitudes (panel) ----------

    public record ProductRequest(
            @NotNull Long categoryId,
            @NotBlank @Size(max = 80) @Pattern(regexp = SKU_REGEX, message = "SKU: letras, números, punto y guiones") String sku,
            @NotBlank @Size(max = 180) String name,
            @Size(max = 200) @Pattern(regexp = SLUG_REGEX, message = "slug inválido") String slug,
            @Size(max = 5000) String description,
            @Size(max = 80) String material,
            @Size(max = 80) String finish,
            @Size(max = 120) String supplier,
            @DecimalMin(value = "0.001") @Digits(integer = 7, fraction = 3) BigDecimal weightGrams,
            @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal basePrice,
            boolean active,
            boolean featured,
            /** Sólo al crear: genera la variante única (para productos sin tallas, p. ej. aretes). */
            @Valid DefaultVariant defaultVariant) {}

    public record DefaultVariant(@Min(0) @Max(100000) Integer initialStock) {}

    public record VariantRequest(
            @NotBlank @Size(max = 100) @Pattern(regexp = SKU_REGEX, message = "SKU: letras, números, punto y guiones") String sku,
            @Size(max = 120) String variantName,
            @Size(max = 50) String size,
            @Size(max = 80) String model,
            @Size(max = 80) String finish,
            @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal price,
            boolean active,
            /** Sólo al crear; requiere permiso INVENTORY_WRITE. Genera un movimiento INITIAL. */
            @Min(0) @Max(100000) Integer initialStock) {}

    public record AddImageRequest(@NotBlank @Size(max = 300) String key,
                                  @Size(max = 200) String altText,
                                  boolean primary) {}

    // ---------- Respuestas (panel) ----------

    public record VariantResponse(Long id, String sku, String variantName, String size, String model, String finish,
                                  BigDecimal price, BigDecimal effectivePrice, boolean active,
                                  int onHand, int reserved, int available) {}

    public record ImageResponse(Long id, String url, String altText, int position, boolean primary) {}

    public record ProductSummaryResponse(Long id, String sku, String name, String slug, Long categoryId,
                                         String categoryName, BigDecimal basePrice, boolean active, boolean featured,
                                         int variantCount, int onHand, int available, String imageUrl) {}

    public record ProductDetailResponse(Long id, String sku, String name, String slug, String description,
                                        String material, String finish, String supplier, BigDecimal weightGrams,
                                        BigDecimal basePrice, boolean active, boolean featured, Long categoryId,
                                        String categoryName, Instant createdAt, Instant updatedAt,
                                        List<VariantResponse> variants, List<ImageResponse> images) {}

    // ---------- Catálogo público ----------

    public record PublicProductCard(String slug, String name, String categoryName, String categorySlug,
                                    String material, BigDecimal minPrice, BigDecimal maxPrice, String imageUrl,
                                    String imageAlt, boolean available, boolean featured) {}

    public record PublicVariant(Long id, String name, String size, String model, String finish, BigDecimal price,
                                int available) {}

    public record PublicImage(String url, String altText) {}

    public record PublicProductDetail(String slug, String sku, String name, String description, String material,
                                      String finish, BigDecimal weightGrams, String categoryName, String categorySlug,
                                      BigDecimal minPrice, BigDecimal maxPrice, List<PublicImage> images,
                                      List<PublicVariant> variants) {}
}
