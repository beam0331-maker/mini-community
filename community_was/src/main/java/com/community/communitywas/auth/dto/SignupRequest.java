package com.community.communitywas.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 개발 가이드 v9.0 5.1 users 컬럼 제약(길이)에 맞춘 입력 검증. 9.3 - SQL Injection/XSS 대비 서버 사이드 검증(Bean Validation) 필수.
 */
public record SignupRequest(

        @NotBlank
        @Size(min = 4, max = 50)
        @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "must contain only letters, digits and underscore")
        String username,

        @NotBlank
        @Size(min = 8, max = 100)
        String password,

        @NotBlank
        @Email
        @Size(max = 100)
        String email,

        @NotBlank
        @Size(max = 50)
        String nickname
) {
}
