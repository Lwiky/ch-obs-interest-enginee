package com.hsbc.obs.interest.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;

public interface MarketRateFixingRepository extends JpaRepository<MarketRateFixing, Long> {
    MarketRateFixing findFirstByRateCodeAndFixingDateLessThanEqualOrderByFixingDateDesc(String rateCode, LocalDate date);
    MarketRateFixing findByRateCodeAndFixingDate(String rateCode, LocalDate date);
    MarketRateFixing findFirstByRateCodeOrderByFixingDateDesc(String rateCode);
}
