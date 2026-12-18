package com.hsbc.obs.interest.engine;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

class EngineCoreTddTests {
    private static final LocalDate FRI = LocalDate.of(2026, 12, 4);
    private static final LocalDate MON = LocalDate.of(2026, 12, 7);
    private static final BigDecimal MAX = new BigDecimal("99999999999.99");

    private CalculationContext ctx(String scheme, String mode, String tierMethod, String option,
                                   LocalDate from, LocalDate to, String balance, String trb,
                                   List<TierBand> tiers) {
        return new CalculationContext("ACC-TEST", "HKD", from, to, new BigDecimal(balance),
                new BigDecimal(trb), BigDecimal.ZERO, false, false, scheme, mode, tierMethod,
                option, "BRHKD0", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ONE, tiers, Map.of(), Map.of(), null, Map.of());
    }

    private List<TierBand> hkdTiers() {
        return List.of(TierBand.simple(1, "0", "99999.99", "0.04"),
                TierBand.simple(2, "100000", "299999.99", "0.05"),
                TierBand.simple(3, "300000", "499999.99", "0.07"),
                TierBand.simple(4, "500000", "99999999999.99", "0.09"));
    }

    @Test
    void tc001_straight_simple_450k_two_days() {
        CalculationContext c = ctx("SCH-HKD-STD-01", "SIMPLE", "STRAIGHT", "C",
                LocalDate.of(2001, 2, 3), LocalDate.of(2001, 2, 5), "450000", "450000", hkdTiers());
        CalculationResult r = InterestEngine.calculate(c);
        assertThat(r.dailyFactor().toPlainString()).isEqualTo("0.00019178082191");
        assertThat(r.rawAmount().toPlainString()).isEqualTo("172.60273971900000");
        assertThat(r.storedAccrual()).isEqualByComparingTo("172.60273");
        assertThat(r.displayAmount()).isEqualByComparingTo("172.60");
        assertThat(r.interestType()).isEqualTo("CREDIT");
    }

    @Test
    void tc002_multi_step_simple_three_slices() {
        CalculationContext c = ctx("SCH-HKD-MULTI-01", "SIMPLE", "MULTI_STEP", "C",
                LocalDate.of(2001, 2, 3), LocalDate.of(2001, 2, 5), "450000", "450000", hkdTiers());
        CalculationResult r = InterestEngine.calculate(c);
        assertThat(r.tierSlices()).hasSize(3);
        assertThat(r.storedAccrual()).isEqualByComparingTo("134.24657");
        assertThat(r.displayAmount()).isEqualByComparingTo("134.25");
    }

    @Test
    void tc003_multi_step_compound_with_opening_accrual_in_highest_slice() {
        CalculationContext base = ctx("SCH-HKD-COMPOUND-01", "COMPOUND", "MULTI_STEP", "C",
                LocalDate.of(2001, 2, 3), LocalDate.of(2001, 2, 5), "450000", "450000", hkdTiers());
        CalculationContext c = new CalculationContext(base.accountId(), base.currency(), base.calculationDate(),
                base.nextProcessingDate(), base.balance(), base.trb(), new BigDecimal("1000"),
                false, false, base.schemeId(), base.calcMode(), base.tierMethod(), base.dayOption(),
                base.baseRateCode(), base.marginPct(), base.marginAdditive(), base.schemeMinRate(),
                base.schemeMaxRate(), base.tiers(), base.fixings(), base.fallbacks(), null, Map.of());
        CalculationResult r = InterestEngine.calculate(c);
        assertThat(r.tierSlices().get(2).amount()).isEqualByComparingTo("151000.01");
        assertThat(r.storedAccrual()).isEqualByComparingTo("134.64064");
        assertThat(r.displayAmount()).isEqualByComparingTo("134.64");
    }

    @Test
    void tc004_exact_tier_boundaries_are_inclusive() {
        CalculationResult lower = InterestEngine.calculate(ctx("S", "SIMPLE", "STRAIGHT", "C",
                FRI, FRI.plusDays(1), "99999.99", "99999.99", hkdTiers()));
        CalculationResult upper = InterestEngine.calculate(ctx("S", "SIMPLE", "STRAIGHT", "C",
                FRI, FRI.plusDays(1), "100000.00", "100000.00", hkdTiers()));
        assertThat(lower.locatedTier().tierIndex()).isEqualTo(1);
        assertThat(lower.storedAccrual()).isEqualByComparingTo("10.95890");
        assertThat(upper.locatedTier().tierIndex()).isEqualTo(2);
        assertThat(upper.storedAccrual()).isEqualByComparingTo("13.69863");
    }

    @Test
    void tc005_zero_balance_produces_zero_accrual() {
        CalculationResult r = InterestEngine.calculate(ctx("S", "SIMPLE", "STRAIGHT", "C",
                FRI, MON, "0.00", "0", hkdTiers()));
        assertThat(r.storedAccrual()).isEqualByComparingTo("0.00000");
        assertThat(r.displayAmount()).isEqualByComparingTo("0.00");
    }

    @Test
    void tc006_two_dimensional_cny_quadrants_actual_over_360() {
        BigDecimal base = BigDecimal.ZERO;
        TierBand q1 = new TierBand(1, base, new BigDecimal("999999.99"), base, new BigDecimal("4999.99"),
                null, base, new BigDecimal("-1"), base, base, BigDecimal.ONE, null);
        TierBand q2 = new TierBand(2, base, new BigDecimal("999999.99"), new BigDecimal("5000"), new BigDecimal("99999999999.99"),
                null, base, base, base, base, BigDecimal.ONE, null);
        TierBand q3 = new TierBand(3, new BigDecimal("1000000"), new BigDecimal("99999999999.99"), base, new BigDecimal("4999.99"),
                null, base, new BigDecimal("-1"), new BigDecimal("0.0001"), base, BigDecimal.ONE, null);
        TierBand q4 = new TierBand(4, new BigDecimal("1000000"), new BigDecimal("99999999999.99"), new BigDecimal("5000"), new BigDecimal("99999999999.99"),
                null, base, base, new BigDecimal("0.0001"), base, BigDecimal.ONE, null);
        List<TierBand> tiers = List.of(q1, q2, q3, q4);
        Map<String, BigDecimal> fixing = Map.of("CNYTDR", new BigDecimal("0.0025"));
        assertThat(calculate(fixing, tiers, "4000", "500000").storedAccrual()).isEqualByComparingTo("0.00000");
        assertThat(calculate(fixing, tiers, "50000", "500000").storedAccrual()).isEqualByComparingTo("0.34722");
        assertThat(calculate(fixing, tiers, "4000", "1200000").storedAccrual()).isEqualByComparingTo("0.00111");
        assertThat(calculate(fixing, tiers, "50000", "1200000").storedAccrual()).isEqualByComparingTo("0.36111");
    }

    private CalculationResult calculate(Map<String, BigDecimal> fixing, List<TierBand> tiers, String balance, String trb) {
        CalculationContext c = new CalculationContext("ACC-CNY", "CNY", FRI, FRI.plusDays(1), new BigDecimal(balance),
                new BigDecimal(trb), BigDecimal.ZERO, false, false, "SCH-CNY", "SIMPLE", "STRAIGHT",
                "B", "CNYTDR", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ONE,
                tiers, fixing, Map.of(), null, Map.of());
        return InterestEngine.calculate(c);
    }

    @Test
    void tc007_staff_bonus_isolation() {
        BigDecimal zero = BigDecimal.ZERO;
        TierBand t1 = new TierBand(1, zero, MAX, zero, new BigDecimal("4999999.99"),
                null, zero, zero, new BigDecimal("0.01"), zero, BigDecimal.ONE, null);
        TierBand t2 = new TierBand(2, zero, MAX, new BigDecimal("5000000"), new BigDecimal("99999999999.99"),
                null, zero, zero, zero, zero, BigDecimal.ONE, null);
        CalculationContext c = new CalculationContext("ACC-STAFF", "HKD", FRI, MON, new BigDecimal("500000"),
                new BigDecimal("500000"), zero, true, false, "SCH-STAFF", "SIMPLE", "STRAIGHT", "C",
                "BRHKD0", zero, zero, zero, BigDecimal.ONE, List.of(t1, t2),
                Map.of("BRHKD0", new BigDecimal("0.00001")), Map.of(), null, Map.of());
        CalculationResult r = InterestEngine.calculate(c);
        assertThat(r.appliedRate()).isEqualByComparingTo("0.01001");
        assertThat(r.dailyFactor().toPlainString()).isEqualTo("0.00002742465753");
        CalculationContext big = new CalculationContext(c.accountId(), c.currency(), c.calculationDate(),
                c.nextProcessingDate(), new BigDecimal("6000000"), new BigDecimal("6000000"), zero,
                true, false, c.schemeId(), c.calcMode(), c.tierMethod(), c.dayOption(), c.baseRateCode(),
                zero, zero, zero, BigDecimal.ONE, c.tiers(), c.fixings(), Map.of(), null, Map.of());
        assertThat(InterestEngine.calculate(big).appliedRate()).isEqualByComparingTo("0.00001");
    }

    @Test
    void tc008_aud_tiers_and_account_tier_source_override() {
        BigDecimal zero = BigDecimal.ZERO;
        List<TierBand> tiers = List.of(
                new TierBand(1, zero, MAX, zero, new BigDecimal("499999.99"), null, new BigDecimal("-0.0275"), zero, zero, zero, BigDecimal.ONE, null),
                new TierBand(2, zero, MAX, new BigDecimal("500000"), new BigDecimal("1499999.99"), null, new BigDecimal("-0.025"), zero, zero, zero, BigDecimal.ONE, "AUDTD2"),
                new TierBand(3, zero, MAX, new BigDecimal("1500000"), new BigDecimal("2999999.99"), null, new BigDecimal("-0.02"), zero, zero, zero, BigDecimal.ONE, null),
                new TierBand(4, zero, MAX, new BigDecimal("3000000"), new BigDecimal("99999999999.99"), null, new BigDecimal("-0.01"), zero, zero, zero, BigDecimal.ONE, null));
        Map<String, BigDecimal> fix = Map.of("ONAUBD", new BigDecimal("0.02575"), "AUDTD2", new BigDecimal("0.025034"));
        assertThat(rate(fix, tiers, "100000").storedAccrual()).isEqualByComparingTo("0.00000");
        assertThat(rate(fix, tiers, "1000000").appliedRate()).isEqualByComparingTo("0.000034");
        assertThat(rate(fix, tiers, "2000000").appliedRate()).isEqualByComparingTo("0.00575");
        assertThat(rate(fix, tiers, "4000000").appliedRate()).isEqualByComparingTo("0.01575");
    }

    private CalculationResult rate(Map<String, BigDecimal> fix, List<TierBand> tiers, String balance) {
        return InterestEngine.calculate(new CalculationContext("ACC-AUD", "AUD", FRI, MON, new BigDecimal(balance),
                new BigDecimal(balance), BigDecimal.ZERO, false, false, "SCH-AUD", "SIMPLE", "STRAIGHT", "C",
                "ONAUBD", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ONE, tiers,
                fix, Map.of(), null, Map.of()));
    }

    @Test
    void tc009_four_layer_pricing_floor_clamp() {
        CalculationContext c = new CalculationContext("ACC-USD", "USD", FRI, MON, new BigDecimal("100000"),
                new BigDecimal("100000"), BigDecimal.ZERO, false, false, "SCH-USD-EMSA", "SIMPLE",
                "STRAIGHT", "C", "USDTD2", new BigDecimal("-0.1"), BigDecimal.ZERO,
                new BigDecimal("0.00001"), new BigDecimal("0.001"),
                List.of(TierBand.simple(1, "0", "99999999999.99", "0")),
                Map.of("USDTD2", new BigDecimal("0.000819")), Map.of(), null, Map.of());
        TierBand tier = new TierBand(1, BigDecimal.ZERO, MAX, BigDecimal.ZERO, MAX,
                null, new BigDecimal("-0.0017"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("0.00001"), new BigDecimal("0.001"), null);
        CalculationResult r = InterestEngine.calculate(new CalculationContext(c.accountId(), c.currency(),
                c.calculationDate(), c.nextProcessingDate(), c.balance(), c.trb(), c.openingAccruedInterest(),
                false, false, c.schemeId(), c.calcMode(), c.tierMethod(), c.dayOption(), c.baseRateCode(),
                c.marginPct(), c.marginAdditive(), c.schemeMinRate(), c.schemeMaxRate(), List.of(tier),
                c.fixings(), Map.of(), null, Map.of()));
        assertThat(r.appliedRate()).isEqualByComparingTo("0.00001");
        assertThat(r.appliedRateStatus()).isEqualTo("MIN_FLOOR_APPLIED");
    }

    @Test
    void tc010_corporate_usd_derived_floor_actual_over_360() {
        TierBand tier = new TierBand(2, BigDecimal.ZERO, MAX, new BigDecimal("20000000.01"),
                new BigDecimal("50000000"), new BigDecimal("0.0007371"), new BigDecimal("-0.0013"),
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("0.00001"), BigDecimal.ONE, null);
        CalculationResult r = InterestEngine.calculate(new CalculationContext("ACC-CORP", "USD", FRI, FRI.plusDays(1),
                new BigDecimal("35000000"), new BigDecimal("35000000"), BigDecimal.ZERO, false, false,
                "SCH-USD-CORP", "SIMPLE", "STRAIGHT", "B", "USDEMD", BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ONE, List.of(tier), Map.of(), Map.of(), null, Map.of()));
        assertThat(r.appliedRate()).isEqualByComparingTo("0.00001");
        assertThat(r.storedAccrual()).isEqualByComparingTo("0.97222");
    }

    @Test
    void tc011_scheme_override_auto_expiry() {
        List<TierBand> tiers = List.of(TierBand.simple(1, "0", "99999999999.99", "0.06"));
        BigDecimal hundredK = new BigDecimal("100000");
        CalculationResult active = InterestEngine.calculate(new CalculationContext("ACC-OVR", "HKD",
                LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1), hundredK, hundredK,
                BigDecimal.ZERO, false, false, "SCH-CIRCCCL07", "SIMPLE", "STRAIGHT", "C",
                "BRHKD0", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ONE,
                tiers, Map.of(), Map.of(), null, Map.of()));
        assertThat(active.storedAccrual()).isEqualByComparingTo("16.43835");
        List<TierBand> expiredTiers = List.of(TierBand.simple(1, "0", "99999999999.99", "0.04"));
        CalculationResult expired = InterestEngine.calculate(new CalculationContext("ACC-OVR", "HKD",
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 2), hundredK, hundredK,
                BigDecimal.ZERO, false, false, "CIRCCCL00", "SIMPLE", "STRAIGHT", "C",
                "BRHKD0", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ONE,
                expiredTiers, Map.of(), Map.of(), null, Map.of()));
        assertThat(expired.storedAccrual()).isEqualByComparingTo("10.95890");
    }

    @Test
    void tc012_method_a_full_month_analytical_result() {
        CalculationResult r = InterestEngine.calculate(ctx("S", "SIMPLE", "STRAIGHT", "A",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), "100000", "100000",
                List.of(TierBand.simple(1, "0", "99999999999.99", "0.06"))));
        assertThat(r.dailyFactor().toPlainString()).isEqualTo("0.00016666666666");
        assertThat(r.storedAccrual()).isEqualByComparingTo("500.00000");
        assertThat(r.displayAmount()).isEqualByComparingTo("500.00");
    }

    @Test
    void tc013_method_c_leap_year_denominator() {
        assertThat(InterestEngine.calculate(ctx("S", "SIMPLE", "STRAIGHT", "C",
                LocalDate.of(2025, 7, 15), LocalDate.of(2025, 7, 16), "100000", "100000",
                List.of(TierBand.simple(1, "0", "99999999999.99", "0.05")))).storedAccrual())
                .isEqualByComparingTo("13.69863");
        CalculationResult leap = InterestEngine.calculate(ctx("S", "SIMPLE", "STRAIGHT", "C",
                LocalDate.of(2024, 7, 15), LocalDate.of(2024, 7, 16), "100000", "100000",
                List.of(TierBand.simple(1, "0", "99999999999.99", "0.05"))));
        assertThat(leap.daysInYear()).isEqualTo(366);
        assertThat(leap.storedAccrual()).isEqualByComparingTo("13.66120");
    }

    @Test
    void tc014_method_e_fixed_365_on_leap_day() {
        CalculationResult r = InterestEngine.calculate(ctx("S", "SIMPLE", "STRAIGHT", "E",
                LocalDate.of(2024, 2, 29), LocalDate.of(2024, 3, 1), "100000", "100000",
                List.of(TierBand.simple(1, "0", "99999999999.99", "0.045"))));
        assertThat(r.dailyFactor().toPlainString()).isEqualTo("0.00012328767123");
        assertThat(r.storedAccrual()).isEqualByComparingTo("12.32876");
        assertThat(r.displayAmount()).isEqualByComparingTo("12.33");
    }

    @Test
    void tc015_three_day_weekend_interval() {
        CalculationResult r = InterestEngine.calculate(ctx("S", "SIMPLE", "STRAIGHT", "C", FRI, MON,
                "100000", "100000", List.of(TierBand.simple(1, "0", "99999999999.99", "0.05"))));
        assertThat(r.elapsedDays()).isEqualTo(3);
        assertThat(r.storedAccrual()).isEqualByComparingTo("41.09589");
        assertThat(r.displayAmount()).isEqualByComparingTo("41.10");
    }

    @Test
    void tc016_mid_interval_rate_change_is_split() {
        CalculationContext base = ctx("S", "SIMPLE", "STRAIGHT", "C", FRI, MON, "100000", "100000",
                List.of(TierBand.simple(1, "0", "99999999999.99", "0.04")));
        Map<LocalDate, BigDecimal> changes = Map.of(LocalDate.of(2026, 12, 5), new BigDecimal("0.05"));
        CalculationResult r = InterestEngine.calculate(new CalculationContext(base.accountId(), base.currency(),
                base.calculationDate(), base.nextProcessingDate(), base.balance(), base.trb(),
                base.openingAccruedInterest(), false, false, base.schemeId(), base.calcMode(),
                base.tierMethod(), base.dayOption(), base.baseRateCode(), base.marginPct(),
                base.marginAdditive(), base.schemeMinRate(), base.schemeMaxRate(), base.tiers(),
                base.fixings(), base.fallbacks(), new BigDecimal("0.04"), changes));
        assertThat(r.storedAccrual()).isEqualByComparingTo("38.35616");
    }
}
