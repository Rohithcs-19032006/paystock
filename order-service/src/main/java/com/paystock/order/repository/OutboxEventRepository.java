package com.paystock.order.repository;

import com.paystock.order.model.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Repository
@Transactional(readOnly = true)
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    // FOR UPDATE SKIP LOCKED ensures multiple poller instances never double-process the same event.
    @Query(value = """
            SELECT * FROM outbox_events
            WHERE processed = false
            ORDER BY created_at ASC
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    @Transactional
    List<OutboxEvent> findUnprocessedForUpdate(@Param("limit") int limit);

    @Transactional
    @Modifying
    @Query("UPDATE OutboxEvent e SET e.processed = true, e.processedAt = :processedAt WHERE e.id = :id")
    int markProcessed(@Param("id") Long id, @Param("processedAt") LocalDateTime processedAt);
}
