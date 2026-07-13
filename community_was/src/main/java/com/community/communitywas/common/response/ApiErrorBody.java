package com.community.communitywas.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * API 명세서 v3.0 2.1, 2.2, 2.5.
 * fields는 400 VALIDATION_ERROR일 때만, retryAfterSeconds는 429/423일 때만 채운다.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorBody(
        String code,
        String message,
        List<FieldErrorDetail> fields,
        Long retryAfterSeconds
) {

    public static ApiErrorBody of(String code, String message) {
        return new ApiErrorBody(code, message, null, null);
    }

    public static ApiErrorBody withFields(String code, String message, List<FieldErrorDetail> fields) {
        return new ApiErrorBody(code, message, fields, null);
    }

    public static ApiErrorBody withRetryAfter(String code, String message, long retryAfterSeconds) {
        return new ApiErrorBody(code, message, null, retryAfterSeconds);
    }
}
