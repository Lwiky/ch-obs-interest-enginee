package com.hsbc.obs.interest.engine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CalculationResult(
        String accountId, LocalDate calculationDate, String schemeId, String dayCountMethod,
        int daysInYear, int elapsedDays, String tierMethod, String calcMode,
        TierBand locatedTier, List<TierSlice> tierSlices, BigDecimal appliedRate,
        BigDecimal dailyFactor, BigDecimal rawAmount, BigDecimal storedAccrual,
        BigDecimal displayAmount, BigDecimal customerCharge, String interestType,
        String reconciliationStatus, String appliedRateStatus) {}
