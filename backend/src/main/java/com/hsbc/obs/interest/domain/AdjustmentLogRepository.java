package com.hsbc.obs.interest.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AdjustmentLogRepository extends JpaRepository<AdjustmentLog, Long> {
    List<AdjustmentLog> findByAccountIdOrderByPostingDateAsc(String accountId);
    boolean existsByIdempotencyKey(String key);
}
