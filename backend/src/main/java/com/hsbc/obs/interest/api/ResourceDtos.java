package com.hsbc.obs.interest.api;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ResourceDtos {
    private ResourceDtos() {}

    public record Account(String accountId, String currency, String productCode, String customerGroup,
                          String staffInd, String nciExemptInd, String schemeOverrideId,
                          LocalDate overrideFromDate, LocalDate overrideToDate,
                          BigDecimal dayEndLedgerBalance, BigDecimal totalRelationshipBalance) {}

    public record Scheme(String schemeId, int versionNo, String schemeName, String calcMode,
                         String tierMethod, String dayOption, String baseRateCode,
                         BigDecimal minRate, BigDecimal maxRate) {}

    public record Tier(long tierId, String schemeId, int tierIndex, BigDecimal trbLower,
                       BigDecimal trbUpper, BigDecimal balLower, BigDecimal balUpper,
                       BigDecimal baseRate, BigDecimal baseSpread, BigDecimal pctVariance,
                       BigDecimal bonusSpread, BigDecimal minRate, BigDecimal maxRate,
                       String rateOverrideCode) {}

    public record Fixing(String rateCode, LocalDate fixingDate, String tenor, BigDecimal appliedRate,
                         String status, String fallbackRateCode) {}

    public record Accrual(Long accrualId, String accountId, LocalDate accrualDate,
                          BigDecimal dayEndBalance, BigDecimal appliedRate, String dailyFactor,
                          BigDecimal accruedAmount, String interestType, String status) {}

    public record Adjustment(Long adjustmentId, String accountId, LocalDate valueDate,
                             LocalDate postingDate, BigDecimal deltaAmount, String idempotencyKey,
                             String reasonCode) {}

    public record Posting(Long instructionId, String accountId, LocalDate periodStart,
                          LocalDate periodEnd, BigDecimal totalInterest, String postingType,
                          String idempotencyKey, String status) {}

    public record Reconciliation(String accountId, LocalDate date, String opening, String dailyTotal,
                                 String adjustmentTotal, String capitalized, String closing,
                                 String status) {}

    public record Scenario(String id, String name, String category, String expected) {}

    public record ScenarioResult(String id, String name, String category, String expected,
                                 String actual, boolean passed, String detail) {}
}
