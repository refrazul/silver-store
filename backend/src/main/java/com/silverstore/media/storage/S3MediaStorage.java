package com.silverstore.media.storage;

import com.silverstore.common.config.AppProperties;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

/**
 * Subida directa a S3 con URL prefirmada (válida 10 minutos, firma tipo y tamaño).
 * Credenciales: cadena estándar de AWS (variables de entorno, perfil o rol de instancia).
 */
@Component
@ConditionalOnProperty(name = "app.media.provider", havingValue = "s3")
public class S3MediaStorage implements MediaStorage {

    private static final Duration UPLOAD_WINDOW = Duration.ofMinutes(10);

    private final S3Client client;
    private final S3Presigner presigner;
    private final String bucket;
    private final String publicBaseUrl;

    public S3MediaStorage(AppProperties props) {
        Region region = Region.of(props.media().s3().region());
        this.bucket = props.media().s3().bucket();
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalStateException("S3_BUCKET es obligatorio con MEDIA_PROVIDER=s3");
        }
        this.client = S3Client.builder().region(region).build();
        this.presigner = S3Presigner.builder().region(region).build();
        this.publicBaseUrl = props.media().publicBaseUrl();
    }

    @Override
    public PresignedUpload presignUpload(String key, String contentType, long sizeBytes) {
        PutObjectRequest put = PutObjectRequest.builder()
                .bucket(bucket).key(key).contentType(contentType).contentLength(sizeBytes)
                .cacheControl("public, max-age=31536000, immutable")
                .build();
        var presigned = presigner.presignPutObject(PutObjectPresignRequest.builder()
                .signatureDuration(UPLOAD_WINDOW).putObjectRequest(put).build());
        return new PresignedUpload(presigned.url().toString(), "PUT",
                Map.of("Content-Type", contentType, "Cache-Control", "public, max-age=31536000, immutable"));
    }

    @Override
    public String publicUrl(String key) {
        return publicBaseUrl + "/" + key;
    }

    @Override
    public void delete(String key) {
        client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
    }

    @PreDestroy
    void close() {
        presigner.close();
        client.close();
    }
}
