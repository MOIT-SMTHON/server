package com.moit.server.media.dto;

import java.util.List;

public record PresignResponse(List<Upload> uploads) {

    public record Upload(String objectKey, String uploadUrl, long expiresInSec) {
    }
}
