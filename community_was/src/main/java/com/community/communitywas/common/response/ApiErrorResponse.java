package com.community.communitywas.common.response;

/**
 * API 명세서 v3.0 2.1 - 실패 응답은 {success:false, error} 봉투를 사용한다.
 */
public record ApiErrorResponse(boolean success, ApiErrorBody error) {

    public static ApiErrorResponse of(ApiErrorBody error) {
        return new ApiErrorResponse(false, error);
    }
}
