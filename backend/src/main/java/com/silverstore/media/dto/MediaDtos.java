package com.silverstore.media.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public final class MediaDtos {
    private MediaDtos() {}

    public record PresignRequest(@NotNull Long productId, @NotBlank String contentType, @Min(1) long sizeBytes) {}

    public record PresignResponse(String key, String uploadUrl, String method, Map<String, String> headers,
                                  String publicUrl, long maxSizeBytes) {}
}
