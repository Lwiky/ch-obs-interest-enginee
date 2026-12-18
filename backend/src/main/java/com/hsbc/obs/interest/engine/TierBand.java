package com.hsbc.obs.interest.engine;

import java.math.BigDecimal;

public record TierBand(int tierIndex, BigDecimal trbLower, BigDecimal trbUpper,
                       BigDecimal balLower, BigDecimal balUpper, BigDecimal baseRate,
                       BigDecimal spread, BigDecimal variance, BigDecimal bonusSpread,
                       BigDecimal minRate, BigDecimal maxRate, String overrideCode) {
    public static TierBand simple(int index, String lower, String upper, String rate) {
        return new TierBand(index, decimal("0"), decimal("99999999999.99"),
                decimal(lower), decimal(upper), decimal(rate), decimal("0"),
                decimal("0"), decimal("0"), decimal("0"), decimal("1"), null);
    }

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }
}
