package com.moit.server.common.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String code, String message, Map<String, Object> data) {

    public static ErrorResponse of(ErrorCode errorCode, String message, Map<String, Object> data) {
        return new ErrorResponse(errorCode.code(), message, data);
    }
}
