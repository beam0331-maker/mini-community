package com.community.communitywas.post.idempotency;

import com.community.communitywas.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * API 명세서 v3.0 2.6 - Idempotency-Key TTL(기본 24시간)이 지난 레코드를 주기적으로 정리한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IdempotencyCleanupScheduler {

    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final AppProperties appProperties;

    @Scheduled(cron = "0 0 * * * *")
    public void cleanupExpiredKeys() {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(appProperties.idempotency().ttlHours());
        idempotencyRecordRepository.deleteAllByCreatedAtBefore(cutoff);
        log.debug("Cleaned up idempotency keys created before {}", cutoff);
    }
}
