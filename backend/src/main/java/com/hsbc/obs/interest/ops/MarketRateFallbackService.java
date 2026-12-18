package com.hsbc.obs.interest.ops;

import com.hsbc.obs.interest.domain.MarketRateFixing;
import com.hsbc.obs.interest.domain.MarketRateFixingRepository;
import com.hsbc.obs.interest.engine.DomainException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class MarketRateFallbackService {
    private final MarketRateFixingRepository repository;

    public MarketRateFallbackService(MarketRateFixingRepository repository) {
        this.repository = repository;
    }

    public FallbackDecision resolve(String rateCode, LocalDate date) {
        MarketRateFixing exact = repository.findByRateCodeAndFixingDate(rateCode, date);
        if (exact != null && "ACTIVE".equals(exact.status)) {
            return new FallbackDecision(exact.appliedRate, "FIXING_APPLIED");
        }
        MarketRateFixing prior = repository.findFirstByRateCodeAndFixingDateLessThanEqualOrderByFixingDateDesc(rateCode, date);
        if (prior != null) {
            return new FallbackDecision(prior.appliedRate, "PRIOR_FIXING_APPLIED");
        }
        MarketRateFixing configured = repository.findFirstByRateCodeOrderByFixingDateDesc(rateCode);
        if (configured != null && configured.fallbackRateCode != null) {
            MarketRateFixing fallback = repository.findFirstByRateCodeAndFixingDateLessThanEqualOrderByFixingDateDesc(
                    configured.fallbackRateCode, date);
            if (fallback != null) return new FallbackDecision(fallback.appliedRate, "FALLBACK_APPLIED");
        }
        throw new DomainException("MISSING_RATE_FIXING", "No fixing or fallback available for " + rateCode);
    }
}
