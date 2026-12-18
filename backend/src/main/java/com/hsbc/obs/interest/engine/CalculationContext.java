package com.hsbc.obs.interest.engine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record CalculationContext(
        String accountId, String currency, LocalDate calculationDate, LocalDate nextProcessingDate,
        BigDecimal balance, BigDecimal trb, BigDecimal openingAccruedInterest,
        boolean staff, boolean nciExempt, String schemeId, String calcMode, String tierMethod,
        String dayOption, String baseRateCode, BigDecimal marginPct, BigDecimal marginAdditive,
        BigDecimal schemeMinRate, BigDecimal schemeMaxRate, List<TierBand> tiers,
        Map<String, BigDecimal> fixings, Map<String, String> fallbacks, BigDecimal fixedRate,
        Map<LocalDate, BigDecimal> rateChanges) {

    public CalculationContext {
        if (tiers == null) tiers = List.of();
        if (fixings == null) fixings = Map.of();
        if (fallbacks == null) fallbacks = Map.of();
        if (rateChanges == null) rateChanges = Map.of();
        if (marginPct == null) marginPct = BigDecimal.ZERO;
        if (marginAdditive == null) marginAdditive = BigDecimal.ZERO;
        if (schemeMinRate == null) schemeMinRate = BigDecimal.ZERO;
        if (schemeMaxRate == null) schemeMaxRate = BigDecimal.ONE;
    }
}
