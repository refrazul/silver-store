package com.silverstore.product.controller;

import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.common.web.PageResponse;
import com.silverstore.product.dto.ProductDtos.AddImageRequest;
import com.silverstore.product.dto.ProductDtos.ImageResponse;
import com.silverstore.product.dto.ProductDtos.ProductDetailResponse;
import com.silverstore.product.dto.ProductDtos.ProductRequest;
import com.silverstore.product.dto.ProductDtos.ProductSummaryResponse;
import com.silverstore.product.dto.ProductDtos.VariantRequest;
import com.silverstore.product.dto.ProductDtos.VariantResponse;
import com.silverstore.product.service.ProductExportService;
import com.silverstore.product.service.ProductImageService;
import com.silverstore.product.service.ProductService;
import com.silverstore.product.service.VariantService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/products")
public class AdminProductController {

    private final ProductService products;
    private final VariantService variants;
    private final ProductImageService images;
    private final ProductExportService export;

    public AdminProductController(ProductService products, VariantService variants, ProductImageService images,
                                  ProductExportService export) {
        this.products = products;
        this.variants = variants;
        this.images = images;
        this.export = export;
    }

    // ----- Productos -----

    @GetMapping
    @PreAuthorize("hasAuthority('CATALOG_READ')")
    public PageResponse<ProductSummaryResponse> list(@AuthenticationPrincipal AuthenticatedUser user,
                                                     @RequestParam(required = false) String q,
                                                     @RequestParam(required = false) Long categoryId,
                                                     @RequestParam(required = false) Boolean active,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "25") int size) {
        return products.search(user.storeId(), q, categoryId, active, page, size);
    }

    @GetMapping("/export.csv")
    @PreAuthorize("hasAuthority('CATALOG_READ')")
    public ResponseEntity<byte[]> exportCsv(@AuthenticationPrincipal AuthenticatedUser user) {
        byte[] body = export.exportCsv(user.storeId()).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"catalogo-" + LocalDate.now() + ".csv\"")
                .body(body);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CATALOG_READ')")
    public ProductDetailResponse get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return products.get(user.storeId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PRODUCT_WRITE')")
    public ProductDetailResponse create(@AuthenticationPrincipal AuthenticatedUser user,
                                        @Valid @RequestBody ProductRequest req) {
        return products.create(user, req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCT_WRITE')")
    public ProductDetailResponse update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                        @Valid @RequestBody ProductRequest req) {
        return products.update(user, id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('PRODUCT_WRITE')")
    public void delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        products.delete(user, id);
    }

    // ----- Variantes -----

    @GetMapping("/{id}/variants")
    @PreAuthorize("hasAuthority('CATALOG_READ')")
    public List<VariantResponse> variants(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return variants.list(user.storeId(), id);
    }

    @PostMapping("/{id}/variants")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PRODUCT_WRITE')")
    public VariantResponse createVariant(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                         @Valid @RequestBody VariantRequest req) {
        return variants.create(user, id, req);
    }

    @PutMapping("/{id}/variants/{variantId}")
    @PreAuthorize("hasAuthority('PRODUCT_WRITE')")
    public VariantResponse updateVariant(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                         @PathVariable Long variantId, @Valid @RequestBody VariantRequest req) {
        return variants.update(user, id, variantId, req);
    }

    @DeleteMapping("/{id}/variants/{variantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('PRODUCT_WRITE')")
    public void deleteVariant(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                              @PathVariable Long variantId) {
        variants.delete(user, id, variantId);
    }

    // ----- Imágenes -----

    @PostMapping("/{id}/images")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MEDIA_WRITE')")
    public ImageResponse addImage(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                  @Valid @RequestBody AddImageRequest req) {
        return images.add(user, id, req);
    }

    @PutMapping("/{id}/images/{imageId}/primary")
    @PreAuthorize("hasAuthority('MEDIA_WRITE')")
    public ImageResponse setPrimary(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                    @PathVariable Long imageId) {
        return images.setPrimary(user, id, imageId);
    }

    @DeleteMapping("/{id}/images/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('MEDIA_WRITE')")
    public void deleteImage(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                            @PathVariable Long imageId) {
        images.delete(user, id, imageId);
    }
}
