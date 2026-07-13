package com.community.communitywas.common.error;

import lombok.Getter;

@Getter
public class AccountLockedException extends BusinessException {

    private final long retryAfterSeconds;

    public AccountLockedException(long retryAfterSeconds) {
        super(ErrorCode.ACCOUNT_LOCKED);
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
