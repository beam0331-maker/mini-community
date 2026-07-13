package com.community.communitywas.common.error;

public class DuplicateException extends BusinessException {

    public DuplicateException(String message) {
        super(ErrorCode.DUPLICATE, message);
    }
}
