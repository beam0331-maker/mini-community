package com.community.communitywas.auth.service;

import com.community.communitywas.auth.dto.LoginRequest;
import com.community.communitywas.auth.dto.LoginResponse;
import com.community.communitywas.auth.dto.MeResponse;
import com.community.communitywas.auth.dto.RefreshResponse;
import com.community.communitywas.auth.dto.SignupRequest;
import com.community.communitywas.auth.dto.SignupResponse;
import com.community.communitywas.config.AppProperties;
import com.community.communitywas.common.error.AccountLockedException;
import com.community.communitywas.common.error.DuplicateException;
import com.community.communitywas.common.error.InvalidCredentialsException;
import com.community.communitywas.common.error.UnauthenticatedException;
import com.community.communitywas.security.jwt.JwtTokenProvider;
import com.community.communitywas.user.entity.User;
import com.community.communitywas.user.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AppProperties appProperties;

    @Transactional
    public SignupResponse signup(SignupRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateException("이미 사용 중인 아이디입니다.");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateException("이미 사용 중인 이메일입니다.");
        }

        User user = new User(
                request.username(),
                passwordEncoder.encode(request.password()),
                request.email(),
                request.nickname());
        userRepository.save(user);

        return new SignupResponse(user.getId(), user.getUsername(), user.getNickname());
    }

    public record LoginResult(String accessToken, String refreshToken, LoginResponse body) {
    }

    @Transactional
    public LoginResult login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(InvalidCredentialsException::new);

        if (user.isLocked()) {
            throw new AccountLockedException(user.remainingLockSeconds());
        }

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            user.registerLoginFailure(
                    appProperties.accountLock().maxFailedAttempts(),
                    appProperties.accountLock().lockDurationSeconds());
            if (user.isLocked()) {
                throw new AccountLockedException(user.remainingLockSeconds());
            }
            throw new InvalidCredentialsException();
        }

        user.registerLoginSuccess();

        String accessToken = jwtTokenProvider.generateAccessToken(user.getId());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());
        LoginResponse body = new LoginResponse(user.getId(), user.getNickname());
        return new LoginResult(accessToken, refreshToken, body);
    }

    public MeResponse me(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthenticatedException("사용자를 찾을 수 없습니다."));
        return new MeResponse(user.getId(), user.getUsername(), user.getNickname());
    }

    public record RefreshResult(String accessToken, RefreshResponse body) {
    }

    public RefreshResult refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new UnauthenticatedException("refresh 토큰이 없습니다.");
        }

        Long userId;
        try {
            userId = jwtTokenProvider.parseRefreshTokenUserId(refreshToken);
        } catch (JwtException | IllegalArgumentException e) {
            throw new UnauthenticatedException("refresh 토큰이 유효하지 않거나 만료되었습니다.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthenticatedException("사용자를 찾을 수 없습니다."));

        String newAccessToken = jwtTokenProvider.generateAccessToken(user.getId());
        return new RefreshResult(newAccessToken, new RefreshResponse(user.getId()));
    }
}
