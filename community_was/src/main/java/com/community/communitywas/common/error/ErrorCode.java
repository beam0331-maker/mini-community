package com.community.communitywas.common.error;

import org.springframework.http.HttpStatus;

/**
 * API 명세서 v3.0 2.2 - 공통 에러 코드 표. 새 에러 코드가 필요하면 이 표에 추가하고,
 * 기존 코드로 표현 가능하면 새로 만들지 않는다.
 */
public enum ErrorCode {

    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "입력값 검증에 실패했습니다."),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "인증이 필요하거나 토큰이 유효하지 않습니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 일치하지 않습니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "해당 리소스에 접근할 권한이 없습니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 리소스를 찾을 수 없습니다."),
    DUPLICATE(HttpStatus.CONFLICT, "이미 사용 중인 아이디 또는 이메일입니다."),
    DUPLICATE_REQUEST(HttpStatus.CONFLICT, "동일한 Idempotency-Key로 다른 요청이 이미 처리되었습니다."),
    ACCOUNT_LOCKED(HttpStatus.LOCKED, "로그인 실패 횟수 초과로 계정이 잠겼습니다."),
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "요청이 너무 많습니다. 잠시 후 다시 시도해주세요."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다."),
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "일시적으로 서비스를 이용할 수 없습니다.");

    private final HttpStatus httpStatus;
    private final String defaultMessage;

    ErrorCode(HttpStatus httpStatus, String defaultMessage) {
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus httpStatus() {
        return httpStatus;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
