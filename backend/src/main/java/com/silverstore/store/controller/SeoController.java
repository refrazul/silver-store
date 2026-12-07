package com.silverstore.store.controller;

import com.silverstore.catalog.entity.Category;
import com.silverstore.catalog.repository.CategoryRepository;
import com.silverstore.common.config.AppProperties;
import com.silverstore.product.entity.Product;
import com.silverstore.product.repository.ProductRepository;
import com.silverstore.store.service.StoreContext;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriUtils;

/**
 * sitemap.xml y robots.txt. El frontend es una SPA estática, así que el backend los genera con el catálogo
 * publicado; Nginx (o el proxy de Vite en desarrollo) los expone en la raíz del sitio.
 */
@RestController
public class SeoController {

    private static final DateTimeFormatter W3C_DATE = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);

    private final StoreContext storeContext;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final String siteUrl;

    public SeoController(StoreContext storeContext, CategoryRepository categories, ProductRepository products,
                         AppProperties props) {
        this.storeContext = storeContext;
        this.categories = categories;
        this.products = products;
        String url = props.siteUrl() == null || props.siteUrl().isBlank() ? "http://localhost:3000" : props.siteUrl();
        this.siteUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    @Transactional(readOnly = true)
    public ResponseEntity<String> sitemap() {
        Long storeId = storeContext.publicStoreId();
        StringBuilder xml = new StringBuilder(4096)
                .append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
                .append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        url(xml, "/", null, "daily", "1.0");
        url(xml, "/catalogo", null, "daily", "0.9");
        List<Category> cats = categories.findAllByStoreIdAndActiveTrueOrderByNameAsc(storeId);
        for (Category c : cats) {
            url(xml, "/categorias/" + segment(c.getSlug()), null, "weekly", "0.8");
        }
        for (Product p : products.findPublished(storeId)) {
            url(xml, "/producto/" + segment(p.getSlug()), p.getUpdatedAt(), "weekly", "0.7");
        }
        xml.append("</urlset>\n");
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic())
                .body(xml.toString());
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> robots() {
        String body = """
                User-agent: *
                Allow: /
                Disallow: /admin
                Disallow: /lista
                Disallow: /api

                Sitemap: %s/sitemap.xml
                """.formatted(siteUrl);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                .body(body);
    }

    private void url(StringBuilder xml, String path, Instant lastModified, String changeFreq, String priority) {
        xml.append("  <url><loc>").append(escape(siteUrl + path)).append("</loc>");
        if (lastModified != null) {
            xml.append("<lastmod>").append(W3C_DATE.format(lastModified)).append("</lastmod>");
        }
        xml.append("<changefreq>").append(changeFreq).append("</changefreq>")
                .append("<priority>").append(priority).append("</priority></url>\n");
    }

    private static String segment(String slug) {
        return UriUtils.encodePathSegment(slug, java.nio.charset.StandardCharsets.UTF_8);
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
