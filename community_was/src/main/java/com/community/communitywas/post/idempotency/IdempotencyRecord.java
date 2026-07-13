package com.community.communitywas.post.idempotency;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * API 명세서 v3.0 2.6, 개발 가이드 0장#8 멱등성 - 게시글 작성처럼 재시도돼도 안전해야 하는 쓰기 API의
 * 처리 결과를 Idempotency-Key 기준으로 저장한다. WAS는 Stateless(0장#1)이며 Pod가 여러 개(replica 2) 떠 있으므로,
 * 인메모리가 아닌 DB에 저장해야 Pod 간에 동일하게 동작한다.
 */
@Entity
@Table(
        name = "idempotency_keys",
        indexes = @Index(name = "idx_idempotency_keys_created_at", columnList = "created_at")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdempotencyRecord {

    @Id
    @Column(length = 36)
    private String idempotencyKey;

    @Column(nullable = false, length = 64)
    private String requestHash;

    @Column(nullable = false)
    private int responseStatus;

    @Lob
    @Column(nullable = false)
    private String responseBody;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public IdempotencyRecord(String idempotencyKey, String requestHash, int responseStatus, String responseBody) {
        this.idempotencyKey = idempotencyKey;
        this.requestHash = requestHash;
        this.responseStatus = responseStatus;
        this.responseBody = responseBody;
        this.createdAt = LocalDateTime.now();
    }

    public boolean isExpired(long ttlHours) {
        return createdAt.plusHours(ttlHours).isBefore(LocalDateTime.now());
    }
}
