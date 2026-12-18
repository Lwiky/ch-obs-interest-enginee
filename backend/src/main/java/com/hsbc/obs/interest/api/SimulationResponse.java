package com.hsbc.obs.interest.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SimulationResponse(String accountId, LocalDate calculationDate, String resolvedSchemeId,
                                 String dayCountMethod, int daysInYear, int elapsedDays,
                                 String tierMethod, String calcMode, TierResultDto locatedTier,
                                 List<SliceResultDto> tierSlices, String appliedRate,
                                 String dailyRateFactor, String rawCalculatedAmount,
                                 BigDecimal dailyAccrualStored, BigDecimal displayAmount,
                                 BigDecimal customerCharge, String interestType,
                                 String reconciliationStatus, String appliedRateStatus) {}
