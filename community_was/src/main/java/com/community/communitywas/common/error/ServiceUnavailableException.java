package com.community.communitywas.common.error;

/**
 * 개발 가이드 v9.0 8.3 Graceful Degradation - DB 등 외부 의존성 장애 시 503로 응답한다.
 */
public class ServiceUnavailableException extends BusinessException {

    public ServiceUnavailableException(String message, Throwable cause) {
        super(ErrorCode.SERVICE_UNAVAILABLE, message);
        initCause(cause);
    }
}
