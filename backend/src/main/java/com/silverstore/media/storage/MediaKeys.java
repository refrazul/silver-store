package com.silverstore.media.storage;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/** Llaves de almacenamiento: stores/{storeId}/products/{productId}/{uuid}.{ext}. */
public final class MediaKeys {
    private MediaKeys() {}

    public static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    private static final Pattern KEY = Pattern.compile(
            "^stores/(\\d+)/products/(\\d+)/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png|webp)$");

    public static String newProductImageKey(Long storeId, Long productId, String contentType) {
        String ext = ALLOWED_TYPES.get(contentType.toLowerCase(Locale.ROOT));
        if (ext == null) throw new IllegalArgumentException("Tipo de imagen no permitido");
        return "stores/" + storeId + "/products/" + productId + "/" + UUID.randomUUID() + "." + ext;
    }

    /** Valida formato y pertenencia de la llave a la tienda y producto indicados. */
    public static boolean belongsTo(String key, Long storeId, Long productId) {
        var m = KEY.matcher(key == null ? "" : key);
        return m.matches() && m.group(1).equals(String.valueOf(storeId)) && m.group(2).equals(String.valueOf(productId));
    }

    public static boolean isValid(String key) {
        return key != null && KEY.matcher(key).matches();
    }
}
