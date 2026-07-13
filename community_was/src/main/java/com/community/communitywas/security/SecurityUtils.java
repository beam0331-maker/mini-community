package com.community.communitywas.security;

import com.community.communitywas.common.error.UnauthenticatedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || !(authentication.getPrincipal() instanceof Long)) {
            throw new UnauthenticatedException("로그인이 필요합니다.");
        }
        return (Long) authentication.getPrincipal();
    }
}
