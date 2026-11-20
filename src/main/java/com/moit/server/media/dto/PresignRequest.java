package com.moit.server.media.dto;

import com.moit.server.media.MediaType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PresignRequest(
        @NotEmpty(message = "올릴 파일이 없어요")
        @Size(max = 7, message = "한 번에 최대 7개까지 올릴 수 있어요")
        List<@Valid FileSpec> files
) {
    public record FileSpec(
            @NotNull(message = "mediaType이 필요해요") MediaType mediaType,
            @NotBlank(message = "mimeType이 필요해요") String mimeType,
            @NotNull(message = "sizeBytes가 필요해요") Long sizeBytes
    ) {
    }
}
