package com.community.communitywas.security;

import com.community.communitywas.common.error.ErrorCode;
import com.community.communitywas.common.response.ApiErrorBody;
import com.community.communitywas.common.response.ApiErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException)
            throws IOException {
        response.setStatus(ErrorCode.FORBIDDEN.httpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        ApiErrorBody body = ApiErrorBody.of(ErrorCode.FORBIDDEN.name(), ErrorCode.FORBIDDEN.defaultMessage());
        response.getWriter().write(objectMapper.writeValueAsString(ApiErrorResponse.of(body)));
    }
}
