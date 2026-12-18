package com.hsbc.obs.interest.engine;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static com.hsbc.obs.interest.engine.PrecisionUtils.round2;
import static com.hsbc.obs.interest.engine.PrecisionUtils.trunc14;
import static com.hsbc.obs.interest.engine.PrecisionUtils.trunc5;

public final class InterestEngine {
    private static final BigDecimal CENT = new BigDecimal("0.01");

    private InterestEngine() {}

    public static CalculationResult calculate(CalculationContext ctx) {
        if (ctx.balance().compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainException("UNAUTHORIZED_OVERDRAFT_DETECTED",
                    "Negative balance " + ctx.balance() + " must be routed to the debit overdraft engine");
        }
        if (ctx.tiers().isEmpty()) {
            throw new DomainException("TIER_CONFIG_MISSING", "No tiers configured for scheme " + ctx.schemeId());
        }
        TierResolver.validate(ctx.tiers());
        TierBand located = TierResolver.locate(ctx.tiers(), ctx.balance(), ctx.trb());

        BigDecimal totalRaw = BigDecimal.ZERO;
        List<TierSlice> slices = new ArrayList<>();
        RateDecision lastDecision = new RateDecision(BigDecimal.ZERO, "BASE_RATE_APPLIED");
        BigDecimal lastFactor = BigDecimal.ZERO;

        for (Segment segment : segments(ctx)) {
            int days = DayCount.days(segment.from(), segment.to(), ctx.dayOption());
            if (days <= 0) continue;
            int denominator = DayCount.denominator(segment.from(), ctx.dayOption());
            BigDecimal segmentRaw = BigDecimal.ZERO;

            if ("MULTI_STEP".equals(ctx.tierMethod())) {
                BigDecimal basis = ctx.balance();
                if ("COMPOUND".equals(ctx.calcMode())) basis = basis.add(ctx.openingAccruedInterest());
                List<TierSlice> segmentSlices = new ArrayList<>();
                for (TierBand tier : ctx.tiers()) {
                    BigDecimal slice = sliceAmount(basis, tier);
                    if (slice.compareTo(BigDecimal.ZERO) <= 0) continue;
                    RateDecision decision = RateComposer.decide(tier, ctx, segment.from(), segment.rate());
                    BigDecimal factor = trunc14(decision.rate().divide(BigDecimal.valueOf(denominator), 20, RoundingMode.HALF_UP));
                    segmentSlices.add(new TierSlice(tier.tierIndex(), tier.balLower(), tier.balUpper(), slice, factor));
                    lastDecision = decision;
                    lastFactor = factor;
                }
                if (!segmentSlices.isEmpty()) {
                    BigDecimal allocated = BigDecimal.ZERO;
                    for (TierSlice slice : segmentSlices) allocated = allocated.add(slice.amount());
                    BigDecimal residual = basis.subtract(allocated);
                    if (residual.compareTo(BigDecimal.ZERO) != 0) {
                        int last = segmentSlices.size() - 1;
                        TierSlice tail = segmentSlices.get(last);
                        segmentSlices.set(last, new TierSlice(tail.tierIndex(), tail.lower(), tail.upper(),
                                tail.amount().add(residual), tail.factor()));
                    }
                }
                for (TierSlice slice : segmentSlices) {
                    BigDecimal amount = "COMPOUND".equals(ctx.calcMode())
                            ? slice.amount().multiply(compoundFactor(slice.factor(), days))
                            : slice.amount().multiply(BigDecimal.valueOf(days)).multiply(slice.factor());
                    segmentRaw = segmentRaw.add(amount);
                }
                slices.addAll(segmentSlices);
            } else {
                RateDecision decision = RateComposer.decide(located, ctx, segment.from(), segment.rate());
                BigDecimal factor = trunc14(decision.rate().divide(BigDecimal.valueOf(denominator), 20, RoundingMode.HALF_UP));
                BigDecimal amount;
                if ("A".equals(ctx.dayOption()) && days == 30) {
                    amount = DayCount.yearFraction(decision.rate(), days, denominator).multiply(ctx.balance());
                } else {
                    amount = ctx.balance().multiply(BigDecimal.valueOf(days)).multiply(factor);
                }
                slices.add(new TierSlice(located.tierIndex(), located.balLower(), located.balUpper(), ctx.balance(), factor));
                segmentRaw = amount;
                lastDecision = decision;
                lastFactor = factor;
            }
            totalRaw = totalRaw.add(segmentRaw);
        }

        BigDecimal stored = trunc5(totalRaw);
        BigDecimal display = round2(stored);
        String interestType = "EXEMPTION_APPLIED".equals(lastDecision.status()) ? "EXEMPTED"
                : stored.compareTo(BigDecimal.ZERO) < 0 ? "NCI"
                : stored.compareTo(BigDecimal.ZERO) == 0 ? "ZERO" : "CREDIT";
        BigDecimal charge = "NCI".equals(interestType) ? round2(stored.abs()) : BigDecimal.ZERO.setScale(2);

        int elapsed = DayCount.days(ctx.calculationDate(), ctx.nextProcessingDate(), ctx.dayOption());
        return new CalculationResult(ctx.accountId(), ctx.calculationDate(), ctx.schemeId(),
                ctx.dayOption(), DayCount.denominator(ctx.calculationDate(), ctx.dayOption()), elapsed,
                ctx.tierMethod(), ctx.calcMode(), located, List.copyOf(slices), lastDecision.rate(),
                lastFactor, totalRaw, stored, display, charge, interestType, "BALANCED",
                lastDecision.status());
    }

    private static BigDecimal sliceAmount(BigDecimal basis, TierBand tier) {
        BigDecimal upper = tier.tierIndex() == 1 ? tier.balUpper() : tier.balUpper().add(CENT);
        return basis.min(upper).subtract(tier.balLower()).max(BigDecimal.ZERO);
    }

    private static BigDecimal compoundFactor(BigDecimal factor, int days) {
        return trunc14(BigDecimal.ONE.add(factor).pow(days).subtract(BigDecimal.ONE));
    }

    private record Segment(LocalDate from, LocalDate to, BigDecimal rate) {}

    private static List<Segment> segments(CalculationContext ctx) {
        List<LocalDate> changeDates = ctx.rateChanges().keySet().stream()
                .filter(d -> !d.isBefore(ctx.calculationDate()) && d.isBefore(ctx.nextProcessingDate()))
                .sorted().toList();
        List<Segment> result = new ArrayList<>();
        LocalDate cursor = ctx.calculationDate();
        BigDecimal currentRate = ctx.fixedRate();
        for (LocalDate change : changeDates) {
            if (change.isAfter(cursor)) result.add(new Segment(cursor, change, currentRate));
            currentRate = ctx.rateChanges().get(change);
            cursor = change;
        }
        result.add(new Segment(cursor, ctx.nextProcessingDate(), currentRate));
        return result;
    }
}
