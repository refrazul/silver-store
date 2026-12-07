package com.silverstore.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

/** Primer hito: registrar un accesorio con variantes y existencias, recibir un pedido y entregarlo. */
class CatalogOrderFlowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void productWithVariantsFlowsFromCatalogToDelivery() throws Exception {
        String token = ownerToken();

        long categoryId = read(call(post("/api/v1/admin/categories"), token,
                Map.of("name", unique("Anillos"), "active", true)).andExpect(status().isCreated())).get("id").asLong();

        String sku = unique("ANI");
        Map<String, Object> product = new HashMap<>();
        product.put("categoryId", categoryId);
        product.put("sku", sku);
        product.put("name", "Anillo corazón " + sku);
        product.put("material", "Plata 925");
        product.put("basePrice", 599);
        product.put("active", true);
        product.put("featured", false);
        JsonNode created = read(call(post("/api/v1/admin/products"), token, product).andExpect(status().isCreated()));
        long productId = created.get("id").asLong();
        String slug = created.get("slug").asText();

        long size6 = createVariant(token, productId, sku + "-06", "6", 2);
        long size7 = createVariant(token, productId, sku + "-07", "7", 4);
        createVariant(token, productId, sku + "-08", "8", 1);

        // Catálogo público: disponible, variantes con su existencia
        JsonNode publicDetail = read(mvc.perform(get("/api/v1/products/" + slug)).andExpect(status().isOk()));
        assertThat(publicDetail.get("variants")).hasSize(3);
        assertThat(publicDetail.get("variants").get(1).get("available").asInt()).isEqualTo(4);

        // SEO: el producto publicado aparece en el sitemap (sin sesión)
        String sitemap = mvc.perform(get("/sitemap.xml")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(sitemap).contains("/producto/" + slug + "</loc>");
        mvc.perform(get("/robots.txt")).andExpect(status().isOk());

        // Solicitud pública: no descuenta ni reserva
        JsonNode order = read(mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("customerName", "Cliente Prueba", "customerPhone", "5512345678",
                        "items", List.of(Map.of("variantId", size7, "quantity", 3), Map.of("variantId", size6, "quantity", 1))))))
                .andExpect(status().isCreated()));
        assertThat(order.get("orderNumber").asText()).startsWith("PED-");
        assertThat(order.get("total").decimalValue()).isEqualByComparingTo("2396");
        assertThat(stock(size7)).containsExactly(4, 0);

        long orderId = jdbc.queryForObject("select id from customer_orders where order_number = ?", Long.class,
                order.get("orderNumber").asText());

        // Confirmar: reserva
        call(post("/api/v1/admin/orders/" + orderId + "/confirm"), token, null).andExpect(status().isOk());
        assertThat(stock(size7)).containsExactly(4, 3);
        assertThat(stock(size6)).containsExactly(2, 1);

        // Listo y entregado: salida definitiva con movimiento SALE
        call(post("/api/v1/admin/orders/" + orderId + "/ready"), token, null).andExpect(status().isOk());
        JsonNode completed = read(call(post("/api/v1/admin/orders/" + orderId + "/complete"), token, null)
                .andExpect(status().isOk()));
        assertThat(completed.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(stock(size7)).containsExactly(1, 0);
        assertThat(stock(size6)).containsExactly(1, 0);
        assertThat(jdbc.queryForObject(
                "select count(*) from inventory_movements where movement_type = 'SALE' and reference_id = ?",
                Integer.class, orderId)).isEqualTo(2);

        // Una variante con historial no se puede eliminar
        call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .delete("/api/v1/admin/products/" + productId + "/variants/" + size7), token, null)
                .andExpect(status().isConflict());
    }

    @Test
    void cancellingConfirmedOrderReleasesReservation() throws Exception {
        String token = ownerToken();
        long categoryId = read(call(post("/api/v1/admin/categories"), token,
                Map.of("name", unique("Aretes"), "active", true))).get("id").asLong();
        String sku = unique("ARE");
        Map<String, Object> product = new HashMap<>();
        product.put("categoryId", categoryId);
        product.put("sku", sku);
        product.put("name", "Arete " + sku);
        product.put("basePrice", 350);
        product.put("active", true);
        product.put("featured", false);
        product.put("defaultVariant", Map.of("initialStock", 2));
        JsonNode created = read(call(post("/api/v1/admin/products"), token, product).andExpect(status().isCreated()));
        long variantId = created.get("variants").get(0).get("id").asLong();
        assertThat(created.get("variants").get(0).get("available").asInt()).isEqualTo(2);

        JsonNode order = read(mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("customerName", "Otra", "customerPhone", "5598765432",
                        "items", List.of(Map.of("variantId", variantId, "quantity", 2)))))));
        long orderId = jdbc.queryForObject("select id from customer_orders where order_number = ?", Long.class,
                order.get("orderNumber").asText());

        call(post("/api/v1/admin/orders/" + orderId + "/confirm"), token, null).andExpect(status().isOk());
        assertThat(stock(variantId)).containsExactly(2, 2);

        // Sin disponibilidad, un ajuste de salida es rechazado
        call(post("/api/v1/admin/inventory/movements"), token,
                Map.of("variantId", variantId, "type", "ADJUSTMENT_OUT", "quantity", 1, "reason", "Merma"))
                .andExpect(status().isConflict());

        call(post("/api/v1/admin/orders/" + orderId + "/cancel"), token, Map.of("reason", "Cliente no respondió"))
                .andExpect(status().isOk());
        assertThat(stock(variantId)).containsExactly(2, 0);
        assertThat(jdbc.queryForObject("select status from inventory_reservations where order_id = ?",
                String.class, orderId)).isEqualTo("RELEASED");
    }

    @Test
    void adjustmentsRequireReasonAndMovementsAreImmutable() throws Exception {
        String token = ownerToken();
        long categoryId = read(call(post("/api/v1/admin/categories"), token,
                Map.of("name", unique("Collares"), "active", true))).get("id").asLong();
        String sku = unique("COL");
        Map<String, Object> product = new HashMap<>();
        product.put("categoryId", categoryId);
        product.put("sku", sku);
        product.put("name", "Collar " + sku);
        product.put("basePrice", 899);
        product.put("active", true);
        product.put("featured", false);
        product.put("defaultVariant", Map.of("initialStock", 5));
        long variantId = read(call(post("/api/v1/admin/products"), token, product))
                .get("variants").get(0).get("id").asLong();

        call(post("/api/v1/admin/inventory/movements"), token,
                Map.of("variantId", variantId, "type", "ADJUSTMENT_OUT", "quantity", 1))
                .andExpect(status().isBadRequest());
        call(post("/api/v1/admin/inventory/movements"), token,
                Map.of("variantId", variantId, "type", "PURCHASE", "quantity", 3))
                .andExpect(status().isCreated());
        assertThat(stock(variantId)).containsExactly(8, 0);

        assertThatThrownBy(() -> jdbc.update("update inventory_movements set quantity = 99 where variant_id = ?", variantId))
                .hasMessageContaining("inmutable");
    }

    private long createVariant(String token, long productId, String sku, String size, int stock) throws Exception {
        Map<String, Object> v = new HashMap<>();
        v.put("sku", sku);
        v.put("size", size);
        v.put("active", true);
        v.put("initialStock", stock);
        return read(call(post("/api/v1/admin/products/" + productId + "/variants"), token, v)
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private List<Integer> stock(long variantId) {
        return jdbc.queryForObject("select quantity_on_hand, quantity_reserved from inventory where variant_id = ?",
                (rs, n) -> List.of(rs.getInt(1), rs.getInt(2)), variantId);
    }
}
