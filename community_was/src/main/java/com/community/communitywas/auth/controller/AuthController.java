package com.community.communitywas.auth.controller;

import com.community.communitywas.auth.dto.LoginRequest;
import com.community.communitywas.auth.dto.LoginResponse;
import com.community.communitywas.auth.dto.MeResponse;
import com.community.communitywas.auth.dto.RefreshResponse;
import com.community.communitywas.auth.dto.SignupRequest;
import com.community.communitywas.auth.dto.SignupResponse;
import com.community.communitywas.auth.service.AuthService;
import com.community.communitywas.common.response.ApiResponse;
import com.community.communitywas.security.SecurityUtils;
import com.community.communitywas.security.jwt.CookieUtil;
import com.community.communitywas.security.jwt.JwtTokenProvider;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API 명세서 v3.0 3.1 인증 엔드포인트.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;
    private final CookieUtil cookieUtil;

    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<SignupResponse>> signup(@Valid @RequestBody SignupRequest request) {
        SignupResponse response = authService.signup(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(response));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request, HttpServletResponse httpResponse) {

        AuthService.LoginResult result = authService.login(request);
        setAuthCookies(httpResponse, result.accessToken(), result.refreshToken());

        return ResponseEntity.ok(ApiResponse.of(result.body()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletResponse httpResponse) {
        cookieUtil.expireCookie(httpResponse, CookieUtil.ACCESS_TOKEN_COOKIE);
        cookieUtil.expireCookie(httpResponse, CookieUtil.REFRESH_TOKEN_COOKIE);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<RefreshResponse>> refresh(
            @CookieValue(name = CookieUtil.REFRESH_TOKEN_COOKIE, required = false) String refreshToken,
            HttpServletResponse httpResponse) {

        AuthService.RefreshResult result = authService.refresh(refreshToken);
        cookieUtil.addCookie(httpResponse, CookieUtil.ACCESS_TOKEN_COOKIE, result.accessToken(),
                jwtTokenProvider.accessTokenValiditySeconds());

        return ResponseEntity.ok(ApiResponse.of(result.body()));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MeResponse>> me() {
        MeResponse response = authService.me(SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.of(response));
    }

    private void setAuthCookies(HttpServletResponse response, String accessToken, String refreshToken) {
        cookieUtil.addCookie(response, CookieUtil.ACCESS_TOKEN_COOKIE, accessToken,
                jwtTokenProvider.accessTokenValiditySeconds());
        cookieUtil.addCookie(response, CookieUtil.REFRESH_TOKEN_COOKIE, refreshToken,
                jwtTokenProvider.refreshTokenValiditySeconds());
    }
}
