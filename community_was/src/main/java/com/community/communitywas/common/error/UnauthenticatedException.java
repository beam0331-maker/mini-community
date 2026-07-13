package com.community.communitywas.common.error;

public class UnauthenticatedException extends BusinessException {

    public UnauthenticatedException(String message) {
        super(ErrorCode.UNAUTHENTICATED, message);
    }
}
