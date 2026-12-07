package com.silverstore.media.storage;

import com.silverstore.common.config.AppProperties;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Almacenamiento en disco para desarrollo local. Imita el flujo de S3: el navegador sube con PUT a una
 * URL del backend (protegida por MEDIA_WRITE) y las imágenes se sirven públicamente bajo /media.
 */
@Component
@ConditionalOnProperty(name = "app.media.provider", havingValue = "local", matchIfMissing = true)
public class LocalMediaStorage implements MediaStorage {

    private final Path root;
    private final String publicBaseUrl;

    public LocalMediaStorage(AppProperties props) {
        this.root = Path.of(props.media().localDir()).toAbsolutePath().normalize();
        this.publicBaseUrl = props.media().publicBaseUrl();
    }

    public Path root() { return root; }

    @Override
    public PresignedUpload presignUpload(String key, String contentType, long sizeBytes) {
        return new PresignedUpload("/api/v1/admin/media/local/" + key, "PUT", Map.of("Content-Type", contentType));
    }

    @Override
    public String publicUrl(String key) {
        return publicBaseUrl + "/" + key;
    }

    @Override
    public void delete(String key) {
        if (!MediaKeys.isValid(key)) return;
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void store(String key, InputStream data, long maxBytes) throws IOException {
        Path target = resolve(key);
        Files.createDirectories(target.getParent());
        Path tmp = Files.createTempFile(target.getParent(), "upload-", ".tmp");
        try (InputStream limited = data) {
            long written = 0;
            byte[] buffer = new byte[8192];
            try (var out = Files.newOutputStream(tmp)) {
                int n;
                while ((n = limited.read(buffer)) != -1) {
                    written += n;
                    if (written > maxBytes) throw new IllegalArgumentException("Imagen demasiado grande");
                    out.write(buffer, 0, n);
                }
            }
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private Path resolve(String key) {
        Path p = root.resolve(key).normalize();
        if (!p.startsWith(root)) throw new IllegalArgumentException("Ruta inválida");
        return p;
    }
}
