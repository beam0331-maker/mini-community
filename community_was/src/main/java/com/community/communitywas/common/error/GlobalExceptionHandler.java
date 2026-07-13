package com.community.communitywas.common.error;

import com.community.communitywas.common.response.ApiErrorBody;
import com.community.communitywas.common.response.ApiErrorResponse;
import com.community.communitywas.common.response.FieldErrorDetail;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AccountLockedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccountLocked(AccountLockedException ex) {
        ApiErrorBody body = ApiErrorBody.withRetryAfter(
                ErrorCode.ACCOUNT_LOCKED.name(), ex.getMessage(), ex.getRetryAfterSeconds());
        return ResponseEntity.status(ErrorCode.ACCOUNT_LOCKED.httpStatus()).body(ApiErrorResponse.of(body));
    }

    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ApiErrorResponse> handleTooManyRequests(TooManyRequestsException ex) {
        ApiErrorBody body = ApiErrorBody.withRetryAfter(
                ErrorCode.TOO_MANY_REQUESTS.name(), ex.getMessage(), ex.getRetryAfterSeconds());
        return ResponseEntity.status(ErrorCode.TOO_MANY_REQUESTS.httpStatus()).body(ApiErrorResponse.of(body));
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessException(BusinessException ex) {
        ErrorCode errorCode = ex.getErrorCode();
        ApiErrorBody body = ApiErrorBody.of(errorCode.name(), ex.getMessage());
        return ResponseEntity.status(errorCode.httpStatus()).body(ApiErrorResponse.of(body));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<FieldErrorDetail> fields = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldErrorDetail)
                .toList();
        ApiErrorBody body = ApiErrorBody.withFields(
                ErrorCode.VALIDATION_ERROR.name(), ErrorCode.VALIDATION_ERROR.defaultMessage(), fields);
        return ResponseEntity.status(ErrorCode.VALIDATION_ERROR.httpStatus()).body(ApiErrorResponse.of(body));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingHeader(MissingRequestHeaderException ex) {
        FieldErrorDetail field = new FieldErrorDetail(ex.getHeaderName(), "must not be blank");
        ApiErrorBody body = ApiErrorBody.withFields(
                ErrorCode.VALIDATION_ERROR.name(), ErrorCode.VALIDATION_ERROR.defaultMessage(), List.of(field));
        return ResponseEntity.status(ErrorCode.VALIDATION_ERROR.httpStatus()).body(ApiErrorResponse.of(body));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleMalformedBody(HttpMessageNotReadableException ex) {
        ApiErrorBody body = ApiErrorBody.of(ErrorCode.VALIDATION_ERROR.name(), "요청 본문을 읽을 수 없습니다.");
        return ResponseEntity.status(ErrorCode.VALIDATION_ERROR.httpStatus()).body(ApiErrorResponse.of(body));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex) {
        log.error("Unexpected exception", ex);
        ApiErrorBody body = ApiErrorBody.of(ErrorCode.INTERNAL_ERROR.name(), ErrorCode.INTERNAL_ERROR.defaultMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiErrorResponse.of(body));
    }

    private FieldErrorDetail toFieldErrorDetail(FieldError fieldError) {
        return new FieldErrorDetail(fieldError.getField(), fieldError.getDefaultMessage());
    }
}
