package com.silverstore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RbacIntegrationTest extends AbstractIntegrationTest {

    @Test
    void adminEndpointsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/v1/admin/products")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/products")).andExpect(status().isOk());
    }

    @Test
    void catalogAdminCannotTouchInventoryOrUsers() throws Exception {
        String owner = ownerToken();
        String username = unique("catalogo").toLowerCase();
        call(post("/api/v1/admin/users"), owner, Map.of("username", username, "email", username + "@test.local",
                "fullName", "Admin Catálogo", "password", "Password-12345", "roles", List.of("CATALOG_ADMIN")))
                .andExpect(status().isCreated());

        String token = login(username, "Password-12345");
        long categoryId = read(call(post("/api/v1/admin/categories"), token,
                Map.of("name", unique("Pulseras"), "active", true)).andExpect(status().isCreated())).get("id").asLong();

        Map<String, Object> product = new HashMap<>();
        product.put("categoryId", categoryId);
        product.put("sku", unique("PUL"));
        product.put("name", "Pulsera");
        product.put("basePrice", 450);
        product.put("active", true);
        product.put("featured", false);
        long productId = read(call(post("/api/v1/admin/products"), token, product)
                .andExpect(status().isCreated())).get("id").asLong();

        // Crear variante sin existencias: permitido. Con existencias: requiere INVENTORY_WRITE.
        call(post("/api/v1/admin/products/" + productId + "/variants"), token,
                Map.of("sku", unique("PUL-V"), "active", true)).andExpect(status().isCreated());
        call(post("/api/v1/admin/products/" + productId + "/variants"), token,
                Map.of("sku", unique("PUL-V"), "active", true, "initialStock", 3)).andExpect(status().isForbidden());

        call(post("/api/v1/admin/inventory/movements"), token,
                Map.of("variantId", 1, "type", "PURCHASE", "quantity", 1)).andExpect(status().isForbidden());
        call(get("/api/v1/admin/users"), token, null).andExpect(status().isForbidden());
        call(get("/api/v1/admin/inventory"), token, null).andExpect(status().isOk());
    }

    @Test
    void onlyOwnerCanGrantPrivilegedRoles() throws Exception {
        String owner = ownerToken();
        String manager = unique("gerente").toLowerCase();
        call(post("/api/v1/admin/users"), owner, Map.of("username", manager, "email", manager + "@test.local",
                "fullName", "Gerente", "password", "Password-12345", "roles", List.of("MANAGER")))
                .andExpect(status().isCreated());
        String token = login(manager, "Password-12345");

        String other = unique("otro").toLowerCase();
        call(post("/api/v1/admin/users"), token, Map.of("username", other, "email", other + "@test.local",
                "fullName", "Otro", "password", "Password-12345", "roles", List.of("OWNER")))
                .andExpect(status().isForbidden());
        call(post("/api/v1/admin/users"), token, Map.of("username", other, "email", other + "@test.local",
                "fullName", "Otro", "password", "Password-12345", "roles", List.of("ORDER_ADMIN")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles[0]").value("ORDER_ADMIN"));
    }

    @Test
    void deactivatedUserLosesAccessImmediately() throws Exception {
        String owner = ownerToken();
        String username = unique("temporal").toLowerCase();
        long id = read(call(post("/api/v1/admin/users"), owner, Map.of("username", username,
                "email", username + "@test.local", "fullName", "Temporal", "password", "Password-12345",
                "roles", List.of("ORDER_ADMIN")))).get("id").asLong();
        String token = login(username, "Password-12345");
        call(get("/api/v1/admin/orders"), token, null).andExpect(status().isOk());

        call(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/admin/users/" + id),
                owner, Map.of("email", username + "@test.local", "fullName", "Temporal", "active", false,
                        "roles", List.of("ORDER_ADMIN"))).andExpect(status().isOk());
        call(get("/api/v1/admin/orders"), token, null).andExpect(status().isUnauthorized());
    }
}
