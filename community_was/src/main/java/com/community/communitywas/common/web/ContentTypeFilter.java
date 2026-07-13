package com.community.communitywas.common.web;

import com.community.communitywas.common.response.ApiErrorBody;
import com.community.communitywas.common.response.ApiErrorResponse;
import com.community.communitywas.common.error.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * API 명세서 v3.0 2.3 - 상태를 변경하는 모든 요청(POST/PUT/DELETE)은 application/json만 허용하고,
 * 그 외(form-urlencoded, multipart, text/plain 등)는 400 VALIDATION_ERROR로 거부한다.
 * 순수 HTML form 기반 CSRF 벡터를 차단하는 부가 방어책이다.
 */
@Component
public class ContentTypeFilter extends OncePerRequestFilter {

    private static final Set<String> STATE_CHANGING_METHODS = Set.of(
            HttpMethod.POST.name(), HttpMethod.PUT.name(), HttpMethod.DELETE.name(), HttpMethod.PATCH.name());

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        if (!STATE_CHANGING_METHODS.contains(request.getMethod()) || request.getContentLength() <= 0) {
            filterChain.doFilter(request, response);
            return;
        }

        MediaType contentType = safeParse(request.getContentType());
        if (contentType == null || !contentType.isCompatibleWith(MediaType.APPLICATION_JSON)) {
            writeValidationError(response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private MediaType safeParse(String contentType) {
        if (contentType == null) {
            return null;
        }
        try {
            return MediaType.parseMediaType(contentType);
        } catch (Exception e) {
            return null;
        }
    }

    private void writeValidationError(HttpServletResponse response) throws IOException {
        response.setStatus(ErrorCode.VALIDATION_ERROR.httpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        ApiErrorBody body = ApiErrorBody.of(ErrorCode.VALIDATION_ERROR.name(), "Content-Type은 application/json만 허용됩니다.");
        response.getWriter().write(objectMapper.writeValueAsString(ApiErrorResponse.of(body)));
    }
}
