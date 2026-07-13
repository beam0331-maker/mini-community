package com.community.communitywas.security;

import com.community.communitywas.common.error.ErrorCode;
import com.community.communitywas.common.response.ApiErrorBody;
import com.community.communitywas.common.response.ApiErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * API 명세서 v3.0 2.1, 2.2 - 인증이 필요한 엔드포인트에 인증 없이 접근하면
 * Spring Security 기본 응답(401 Unauthorized, 빈 본문) 대신 공통 에러 봉투로 응답한다.
 */
@Component
public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
            throws IOException {
        response.setStatus(ErrorCode.UNAUTHENTICATED.httpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        ApiErrorBody body = ApiErrorBody.of(ErrorCode.UNAUTHENTICATED.name(), ErrorCode.UNAUTHENTICATED.defaultMessage());
        response.getWriter().write(objectMapper.writeValueAsString(ApiErrorResponse.of(body)));
    }
}
