package com.silverstore.media.storage;

/** Almacén de fotografías. Implementaciones: local (desarrollo) y S3 (producción). */
public interface MediaStorage {

    /** Prepara una subida directa (PUT) del navegador al almacén. */
    PresignedUpload presignUpload(String key, String contentType, long sizeBytes);

    /** URL pública controlada con la que el catálogo muestra la imagen. */
    String publicUrl(String key);

    void delete(String key);

    record PresignedUpload(String uploadUrl, String method, java.util.Map<String, String> headers) {}
}
