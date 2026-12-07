package com.silverstore.media.controller;

import com.silverstore.common.exception.BusinessException;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.media.dto.MediaDtos.PresignRequest;
import com.silverstore.media.dto.MediaDtos.PresignResponse;
import com.silverstore.media.service.MediaService;
import com.silverstore.media.storage.LocalMediaStorage;
import com.silverstore.media.storage.MediaKeys;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.Locale;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/media")
@PreAuthorize("hasAuthority('MEDIA_WRITE')")
public class MediaController {

    private final MediaService mediaService;
    private final Optional<LocalMediaStorage> localStorage;

    public MediaController(MediaService mediaService, Optional<LocalMediaStorage> localStorage) {
        this.mediaService = mediaService;
        this.localStorage = localStorage;
    }

    /** Paso 1: el panel solicita una URL de subida. Paso 2: sube con PUT. Paso 3: registra la imagen en el producto. */
    @PostMapping("/presign")
    public PresignResponse presign(@AuthenticationPrincipal AuthenticatedUser user,
                                   @Valid @RequestBody PresignRequest req) {
        return mediaService.presign(user, req);
    }

    /** Destino de subida en modo local (equivalente a la URL prefirmada de S3). */
    @PutMapping("/local/stores/{storeId}/products/{productId}/{file:.+}")
    public ResponseEntity<Void> localUpload(@AuthenticationPrincipal AuthenticatedUser user,
                                            @PathVariable Long storeId, @PathVariable Long productId,
                                            @PathVariable String file, HttpServletRequest request) throws IOException {
        LocalMediaStorage storage = localStorage.orElseThrow(() ->
                new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Almacenamiento local deshabilitado"));
        String key = "stores/" + storeId + "/products/" + productId + "/" + file;
        if (!user.storeId().equals(storeId) || !MediaKeys.belongsTo(key, storeId, productId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_KEY", "Llave de imagen inválida");
        }
        String contentType = request.getContentType() == null ? "" : request.getContentType().toLowerCase(Locale.ROOT);
        mediaService.validate(contentType, Math.max(request.getContentLengthLong(), 1));
        String expectedExt = MediaKeys.ALLOWED_TYPES.get(contentType);
        if (!key.endsWith("." + expectedExt)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE_TYPE", "El tipo no coincide con la llave");
        }
        try {
            storage.store(key, request.getInputStream(), mediaService.maxSizeBytes());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "IMAGE_TOO_LARGE", e.getMessage());
        }
        return ResponseEntity.ok().build();
    }
}
