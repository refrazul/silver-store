package com.silverstore.store.dto;

import com.silverstore.store.entity.Store;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class StoreDtos {
    private StoreDtos() {}

    public record StoreResponse(Long id, String name, String slug, String whatsappNumber, String currency,
                                String address, String openingHours, String mapsUrl, String instagramUrl,
                                int lowStockThreshold) {
        public static StoreResponse from(Store s) {
            return new StoreResponse(s.getId(), s.getName(), s.getSlug(), s.getWhatsappNumber(), s.getCurrency(),
                    s.getAddress(), s.getOpeningHours(), s.getMapsUrl(), s.getInstagramUrl(),
                    s.getLowStockThreshold());
        }
    }

    public record UpdateStoreRequest(
            @NotBlank @Size(max = 150) String name,
            @Pattern(regexp = "^$|^[0-9]{10,15}$", message = "número con lada internacional, sólo dígitos (ej. 5215512345678)")
            String whatsappNumber,
            @Size(max = 500) String address,
            @Size(max = 500) String openingHours,
            @Size(max = 500) String mapsUrl,
            @Size(max = 300) String instagramUrl,
            @Min(0) int lowStockThreshold) {}

    public record DashboardResponse(long activeProducts, long activeVariants, long totalUnits,
                                    long lowStockVariants, long pendingOrders, long confirmedOrders,
                                    long readyOrders) {}
}
