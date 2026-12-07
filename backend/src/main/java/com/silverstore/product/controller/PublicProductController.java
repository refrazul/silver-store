package com.silverstore.product.controller;

import com.silverstore.common.web.PageResponse;
import com.silverstore.product.dto.ProductDtos.PublicProductCard;
import com.silverstore.product.dto.ProductDtos.PublicProductDetail;
import com.silverstore.product.service.ProductQueryService;
import com.silverstore.store.service.StoreContext;
import java.util.List;
import org.springframework.web.bind.annotation.*;

/** Catálogo público: sin autenticación. */
@RestController
@RequestMapping("/api/v1/products")
public class PublicProductController {

    private final ProductQueryService queries;
    private final StoreContext storeContext;

    public PublicProductController(ProductQueryService queries, StoreContext storeContext) {
        this.queries = queries;
        this.storeContext = storeContext;
    }

    @GetMapping
    public PageResponse<PublicProductCard> search(@RequestParam(required = false) String q,
                                                  @RequestParam(required = false) String category,
                                                  @RequestParam(required = false) String material,
                                                  @RequestParam(required = false) Boolean featured,
                                                  @RequestParam(required = false) String sort,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "24") int size) {
        return queries.search(storeContext.publicStoreId(), q, category, material, featured, sort, page, size);
    }

    @GetMapping("/materials")
    public List<String> materials() {
        return queries.materials(storeContext.publicStoreId());
    }

    @GetMapping("/{slug}")
    public PublicProductDetail get(@PathVariable String slug) {
        return queries.bySlug(storeContext.publicStoreId(), slug);
    }
}
