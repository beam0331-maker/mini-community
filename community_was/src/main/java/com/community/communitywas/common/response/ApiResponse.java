package com.community.communitywas.common.response;

/**
 * API 명세서 v3.0 2.1 - 성공 응답은 {success:true, data} 봉투를 사용한다.
 */
public record ApiResponse<T>(boolean success, T data) {

    public static <T> ApiResponse<T> of(T data) {
        return new ApiResponse<>(true, data);
    }
}
