package com.community.communitywas.common.error;

/**
 * API 명세서 v3.0 2.6 - 동일한 Idempotency-Key로 다른 요청 본문이 들어온 경우.
 */
public class DuplicateRequestException extends BusinessException {

    public DuplicateRequestException(String message) {
        super(ErrorCode.DUPLICATE_REQUEST, message);
    }
}
