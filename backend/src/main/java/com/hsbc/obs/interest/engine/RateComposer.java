package com.hsbc.obs.interest.engine;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class RateComposer {
    private RateComposer() {}

    public static BigDecimal compose(TierBand tier, CalculationContext ctx, LocalDate date, BigDecimal segmentRate) {
        return decide(tier, ctx, date, segmentRate).rate();
    }

    public static RateDecision decide(TierBand tier, CalculationContext ctx, LocalDate date, BigDecimal segmentRate) {
        BigDecimal source = sourceRate(tier, ctx, date, segmentRate);
        BigDecimal base = source.multiply(BigDecimal.ONE.add(ctx.marginPct())).add(ctx.marginAdditive());
        BigDecimal tierRate = base.multiply(BigDecimal.ONE.add(tier.variance() == null ? BigDecimal.ZERO : tier.variance()))
                .add(tier.spread() == null ? BigDecimal.ZERO : tier.spread())
                .add(tier.bonusSpread() == null ? BigDecimal.ZERO : tier.bonusSpread());

        BigDecimal floor = tier.minRate() != null && tier.minRate().compareTo(BigDecimal.ZERO) > 0
                ? tier.minRate() : ctx.schemeMinRate();
        BigDecimal cap = tier.maxRate() != null && tier.maxRate().compareTo(BigDecimal.ONE) < 0
                ? tier.maxRate() : ctx.schemeMaxRate();

        String status = "BASE_RATE_APPLIED";
        BigDecimal result = tierRate;
        if (floor != null && result.compareTo(floor) < 0) {
            result = floor;
            status = "MIN_FLOOR_APPLIED";
        } else if (cap != null && result.compareTo(cap) > 0) {
            result = cap;
            status = "MAX_CAP_APPLIED";
        }
        if (ctx.nciExempt() && result.compareTo(BigDecimal.ZERO) < 0) {
            result = BigDecimal.ZERO;
            status = "EXEMPTION_APPLIED";
        }
        return new RateDecision(result, status);
    }

    private static BigDecimal sourceRate(TierBand tier, CalculationContext ctx, LocalDate date, BigDecimal segmentRate) {
        if (segmentRate != null) return segmentRate;
        if (ctx.fixedRate() != null) return ctx.fixedRate();
        if (tier.baseRate() != null) return tier.baseRate();
        if (tier.overrideCode() != null) return fixing(tier.overrideCode(), ctx, date);
        return fixing(ctx.baseRateCode(), ctx, date);
    }

    private static BigDecimal fixing(String code, CalculationContext ctx, LocalDate date) {
        BigDecimal direct = ctx.fixings().get(code);
        if (direct != null) return direct;
        String fallback = ctx.fallbacks().get(code);
        if (fallback != null && ctx.fixings().containsKey(fallback)) return ctx.fixings().get(fallback);
        throw new DomainException("MISSING_RATE_FIXING",
                "No fixing and no configured fallback for " + code + " on " + date);
    }
}
