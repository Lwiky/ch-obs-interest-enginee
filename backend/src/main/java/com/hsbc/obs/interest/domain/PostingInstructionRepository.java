package com.hsbc.obs.interest.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PostingInstructionRepository extends JpaRepository<PostingInstruction, Long> {
    List<PostingInstruction> findByAccountIdOrderByPeriodStartAsc(String accountId);
    boolean existsByIdempotencyKey(String key);
}
