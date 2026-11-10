package com.towson.tasktodo.repository;

import com.towson.tasktodo.entity.SyncLog;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SyncLogRepository extends JpaRepository<SyncLog, Long> {

    List<SyncLog> findTop20ByOrderByRunAtDesc();

    Optional<SyncLog> findFirstByOrderByRunAtDesc();

    long countByOutcome(SyncLog.Outcome outcome);
}
