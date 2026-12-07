package com.silverstore.media.service;

import com.silverstore.common.config.AppProperties;
import com.silverstore.common.exception.BusinessException;
import com.silverstore.common.exception.NotFoundException;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.media.dto.MediaDtos.PresignRequest;
import com.silverstore.media.dto.MediaDtos.PresignResponse;
import com.silverstore.media.storage.MediaKeys;
import com.silverstore.media.storage.MediaStorage;
import com.silverstore.product.repository.ProductRepository;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MediaService {

    private final MediaStorage storage;
    private final ProductRepository products;
    private final long maxSizeBytes;

    public MediaService(MediaStorage storage, ProductRepository products, AppProperties props) {
        this.storage = storage;
        this.products = products;
        this.maxSizeBytes = props.media().maxSizeBytes();
    }

    public long maxSizeBytes() { return maxSizeBytes; }

    @Transactional(readOnly = true)
    public PresignResponse presign(AuthenticatedUser actor, PresignRequest req) {
        String contentType = req.contentType().toLowerCase(Locale.ROOT);
        validate(contentType, req.sizeBytes());
        products.findByIdAndStoreId(req.productId(), actor.storeId())
                .orElseThrow(() -> new NotFoundException("Producto", req.productId()));
        String key = MediaKeys.newProductImageKey(actor.storeId(), req.productId(), contentType);
        MediaStorage.PresignedUpload upload = storage.presignUpload(key, contentType, req.sizeBytes());
        return new PresignResponse(key, upload.uploadUrl(), upload.method(), upload.headers(),
                storage.publicUrl(key), maxSizeBytes);
    }

    public void validate(String contentType, long sizeBytes) {
        if (!MediaKeys.ALLOWED_TYPES.containsKey(contentType)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE_TYPE",
                    "Formato no permitido. Usa JPG, PNG o WebP (recomendado).");
        }
        if (sizeBytes <= 0 || sizeBytes > maxSizeBytes) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "IMAGE_TOO_LARGE",
                    "La imagen debe pesar como máximo " + (maxSizeBytes / 1024 / 1024) + " MB");
        }
    }
}
