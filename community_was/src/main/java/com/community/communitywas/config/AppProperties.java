package com.community.communitywas.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Cors cors,
        RateLimit rateLimit,
        AccountLock accountLock,
        Idempotency idempotency
) {
    public record Cors(List<String> allowedOrigins) {
    }

    public record RateLimit(Bucket login, Bucket signup) {
    }

    public record Bucket(int capacity, long windowSeconds) {
    }

    public record AccountLock(int maxFailedAttempts, long lockDurationSeconds) {
    }

    public record Idempotency(long ttlHours) {
    }
}
