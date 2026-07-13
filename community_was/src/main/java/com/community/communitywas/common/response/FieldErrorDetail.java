package com.community.communitywas.common.response;

/**
 * API 명세서 v3.0 2.1 - 400 VALIDATION_ERROR 응답의 error.fields 항목.
 */
public record FieldErrorDetail(String field, String reason) {
}
