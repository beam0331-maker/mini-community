package com.community.communitywas.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 개발 가이드 v9.0 5.1 users 테이블.
 */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 255)
    private String password;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false, length = 50)
    private String nickname;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // 개발 가이드 9.2 - Rate Limiting과 별개로, 계정 단위 무차별 대입 공격 방어를 위한 로그인 실패 잠금 상태.
    @Column(nullable = false)
    private int failedLoginAttempts;

    private LocalDateTime accountLockedUntil;

    public User(String username, String password, String email, String nickname) {
        this.username = username;
        this.password = password;
        this.email = email;
        this.nickname = nickname;
        this.createdAt = LocalDateTime.now();
        this.failedLoginAttempts = 0;
    }

    public boolean isLocked() {
        return accountLockedUntil != null && accountLockedUntil.isAfter(LocalDateTime.now());
    }

    public long remainingLockSeconds() {
        if (!isLocked()) {
            return 0L;
        }
        return java.time.Duration.between(LocalDateTime.now(), accountLockedUntil).getSeconds() + 1;
    }

    public void registerLoginFailure(int maxFailedAttempts, long lockDurationSeconds) {
        this.failedLoginAttempts++;
        if (this.failedLoginAttempts >= maxFailedAttempts) {
            this.accountLockedUntil = LocalDateTime.now().plusSeconds(lockDurationSeconds);
            this.failedLoginAttempts = 0;
        }
    }

    public void registerLoginSuccess() {
        this.failedLoginAttempts = 0;
        this.accountLockedUntil = null;
    }
}
