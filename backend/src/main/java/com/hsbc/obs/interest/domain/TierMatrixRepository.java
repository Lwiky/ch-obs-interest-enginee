package com.hsbc.obs.interest.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TierMatrixRepository extends JpaRepository<TierMatrix, Long> {
    List<TierMatrix> findBySchemeIdOrderByTierIndexAsc(String schemeId);
    void deleteBySchemeId(String schemeId);
}
