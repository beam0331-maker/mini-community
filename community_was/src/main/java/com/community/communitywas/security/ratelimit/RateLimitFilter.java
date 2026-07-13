package com.community.communitywas.security.ratelimit;

import com.community.communitywas.common.error.ErrorCode;
import com.community.communitywas.common.response.ApiErrorBody;
import com.community.communitywas.common.response.ApiErrorResponse;
import com.community.communitywas.config.AppProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 개발 가이드 v9.0 0장#10, 9.2 - 로그인/회원가입 API는 IP 기준으로 요청 횟수를 제한해
 * 무차별 대입 공격(Brute Force)을 방어한다.
 */
@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private static final String LOGIN_PATH = "/api/auth/login";
    private static final String SIGNUP_PATH = "/api/auth/signup";

    private final InMemoryRateLimiter rateLimiter;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        AppProperties.Bucket bucket = resolveBucket(path);

        if (bucket == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String key = path + ":" + clientIp(request);
        if (!rateLimiter.tryConsume(key, bucket.capacity(), bucket.windowSeconds())) {
            long retryAfter = rateLimiter.remainingSeconds(key, bucket.windowSeconds());
            writeTooManyRequests(response, retryAfter);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private AppProperties.Bucket resolveBucket(String path) {
        if (LOGIN_PATH.equals(path)) {
            return appProperties.rateLimit().login();
        }
        if (SIGNUP_PATH.equals(path)) {
            return appProperties.rateLimit().signup();
        }
        return null;
    }

    private String clientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwardedFor)) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void writeTooManyRequests(HttpServletResponse response, long retryAfterSeconds) throws IOException {
        response.setStatus(ErrorCode.TOO_MANY_REQUESTS.httpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        ApiErrorBody body = ApiErrorBody.withRetryAfter(
                ErrorCode.TOO_MANY_REQUESTS.name(), ErrorCode.TOO_MANY_REQUESTS.defaultMessage(), retryAfterSeconds);
        response.getWriter().write(objectMapper.writeValueAsString(ApiErrorResponse.of(body)));
    }
}
