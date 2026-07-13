package com.community.communitywas.post.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, String> {

    void deleteAllByCreatedAtBefore(LocalDateTime cutoff);
}
