package com.hsbc.obs.interest.api;

import com.hsbc.obs.interest.domain.MarketRateFixingRepository;
import com.hsbc.obs.interest.engine.*;
import com.hsbc.obs.interest.ops.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.hsbc.obs.interest.engine.PrecisionUtils.round2;
import static com.hsbc.obs.interest.engine.PrecisionUtils.trunc14;
import static com.hsbc.obs.interest.engine.PrecisionUtils.trunc5;

@Service
public class GoldenScenarioService {
    private static final LocalDate FRI = LocalDate.of(2026, 12, 4);
    private static final LocalDate MON = LocalDate.of(2026, 12, 7);
    private static final BigDecimal MAX = new BigDecimal("99999999999.99");
    private final BackdatedAdjustmentService backdated;
    private final ReconciliationService reconciliation;
    private final MarketRateFallbackService fallback;
    private final MarketRateFixingRepository fixings;

    public GoldenScenarioService(BackdatedAdjustmentService backdated, ReconciliationService reconciliation,
                                 MarketRateFallbackService fallback, MarketRateFixingRepository fixings) {
        this.backdated = backdated;
        this.reconciliation = reconciliation;
        this.fallback = fallback;
        this.fixings = fixings;
    }

    public List<ResourceDtos.Scenario> metadata() {
        return cases().stream().map(c -> new ResourceDtos.Scenario(c.id(), c.name(), c.category(), c.expected())).toList();
    }

    public List<ResourceDtos.ScenarioResult> run() {
        List<ResourceDtos.ScenarioResult> results = new ArrayList<>();
        for (ScenarioCase scenario : cases()) {
            try {
                String actual = scenario.actual().call();
                results.add(new ResourceDtos.ScenarioResult(scenario.id(), scenario.name(), scenario.category(),
                        scenario.expected(), actual, scenario.expected().equals(actual), ""));
            } catch (DomainException ex) {
                results.add(new ResourceDtos.ScenarioResult(scenario.id(), scenario.name(), scenario.category(),
                        scenario.expected(), ex.code(), scenario.expected().equals(ex.code()), ex.getMessage()));
            } catch (Exception ex) {
                results.add(new ResourceDtos.ScenarioResult(scenario.id(), scenario.name(), scenario.category(),
                        scenario.expected(), ex.getClass().getSimpleName(), false, ex.getMessage()));
            }
        }
        return results;
    }

    private List<ScenarioCase> cases() {
        List<ScenarioCase> cases = new ArrayList<>();
        cases.add(case1("TC-001", "Straight tier simple interest", "A", "172.60273",
                () -> stored(ctx("S", "SIMPLE", "STRAIGHT", "C", date(2001, 2, 3), date(2001, 2, 5),
                        "450000", "450000", hkdTiers()))));
        cases.add(case1("TC-002", "Multi-step simple slicing", "A", "134.24657",
                () -> stored(ctx("S", "SIMPLE", "MULTI_STEP", "C", date(2001, 2, 3), date(2001, 2, 5),
                        "450000", "450000", hkdTiers()))));
        cases.add(case1("TC-003", "Multi-step compounding with opening accrual", "A", "134.64064",
                () -> stored(withOpening(ctx("S", "COMPOUND", "MULTI_STEP", "C", date(2001, 2, 3),
                        date(2001, 2, 5), "450000", "450000", hkdTiers()), "1000"))));
        cases.add(new ScenarioCase("TC-004", "Exact tier boundary", "A", "10.95890|13.69863", () -> {
            String lower = stored(ctx("S", "SIMPLE", "STRAIGHT", "C", FRI, FRI.plusDays(1), "99999.99", "99999.99", hkdTiers()));
            String upper = stored(ctx("S", "SIMPLE", "STRAIGHT", "C", FRI, FRI.plusDays(1), "100000", "100000", hkdTiers()));
            return lower + "|" + upper;
        }));
        cases.add(case1("TC-005", "Zero balance", "A", "0.00000",
                () -> stored(ctx("S", "SIMPLE", "STRAIGHT", "C", FRI, MON, "0", "0", hkdTiers()))));
        cases.add(new ScenarioCase("TC-006", "CNY 2D matrix quadrants", "B", "0.00000|0.34722|0.00111|0.36111", () -> {
            List<TierBand> tiers = cnyTiers();
            return join(Map.of("CNYTDR", d("0.0025")), tiers,
                    List.of("4000|500000", "50000|500000", "4000|1200000", "50000|1200000"));
        }));
        cases.add(new ScenarioCase("TC-007", "Staff salary preferential spread", "B", "0.01001|0.00001", () -> {
            List<TierBand> tiers = List.of(
                    new TierBand(1, ZERO, MAX, ZERO, new BigDecimal("4999999.99"), null, ZERO, ZERO, d("0.01"), ZERO, BigDecimal.ONE, null),
                    new TierBand(2, ZERO, MAX, new BigDecimal("5000000"), MAX, null, ZERO, ZERO, ZERO, ZERO, BigDecimal.ONE, null));
            return rate(Map.of("BRHKD0", d("0.00001")), tiers, "500000", true) + "|"
                    + rate(Map.of("BRHKD0", d("0.00001")), tiers, "6000000", true);
        }));
        cases.add(new ScenarioCase("TC-008", "AUD tier override", "B", "0.00000|0.000034|0.00575|0.01575", () -> {
            List<TierBand> tiers = audTiers();
            Map<String, BigDecimal> fix = Map.of("ONAUBD", d("0.02575"), "AUDTD2", d("0.025034"),
                    "BRHKD0", d("0.02575"));
            return rate(fix, tiers, "100000", false) + "|" + rate(fix, tiers, "1000000", false) + "|"
                    + rate(fix, tiers, "2000000", false) + "|" + rate(fix, tiers, "4000000", false);
        }));
        cases.add(case1("TC-009", "Four-layer floor clamp", "B", "0.00001", () ->
                InterestEngine.calculate(usdContext()).appliedRate().toPlainString()));
        cases.add(case1("TC-010", "Corporate USD derived floor", "B", "0.97222", () ->
                stored(usdCorporateContext())));
        cases.add(new ScenarioCase("TC-011", "Scheme override auto expiry", "B", "16.43835|10.95890", () ->
                stored(ctx("CIRCCCL07", "SIMPLE", "STRAIGHT", "C", date(2026, 12, 31), date(2027, 1, 1),
                        "100000", "100000", single("0.06"))) + "|"
                        + stored(ctx("CIRCCCL00", "SIMPLE", "STRAIGHT", "C", date(2027, 1, 1), date(2027, 1, 2),
                        "100000", "100000", single("0.04")))));
        cases.add(case1("TC-012", "Method A 30/360", "C", "500.00000", () ->
                stored(ctx("S", "SIMPLE", "STRAIGHT", "A", date(2026, 1, 1), date(2026, 1, 31),
                        "100000", "100000", single("0.06")))));
        cases.add(new ScenarioCase("TC-013", "Method C leap denominator", "C", "13.69863|13.66120", () ->
                stored(ctx("S", "SIMPLE", "STRAIGHT", "C", date(2025, 7, 15), date(2025, 7, 16),
                        "100000", "100000", single("0.05"))) + "|"
                        + stored(ctx("S", "SIMPLE", "STRAIGHT", "C", date(2024, 7, 15), date(2024, 7, 16),
                        "100000", "100000", single("0.05")))));
        cases.add(case1("TC-014", "Method E fixed 365", "C", "12.32876", () ->
                stored(ctx("S", "SIMPLE", "STRAIGHT", "E", date(2024, 2, 29), date(2024, 3, 1),
                        "100000", "100000", single("0.045")))));
        cases.add(case1("TC-015", "Weekend interval", "C", "41.09589", () ->
                stored(ctx("S", "SIMPLE", "STRAIGHT", "C", FRI, MON, "100000", "100000", single("0.05")))));
        cases.add(new ScenarioCase("TC-016", "Mid-weekend rate split", "C", "38.35616", () -> {
            CalculationContext base = ctx("S", "SIMPLE", "STRAIGHT", "C", FRI, MON, "100000", "100000", single("0.04"));
            return InterestEngine.calculate(new CalculationContext(base.accountId(), base.currency(), base.calculationDate(),
                    base.nextProcessingDate(), base.balance(), base.trb(), base.openingAccruedInterest(), false, false,
                    base.schemeId(), base.calcMode(), base.tierMethod(), base.dayOption(), base.baseRateCode(),
                    base.marginPct(), base.marginAdditive(), base.schemeMinRate(), base.schemeMaxRate(), base.tiers(),
                    base.fixings(), base.fallbacks(), d("0.04"), Map.of(date(2026, 12, 5), d("0.05"))))
                    .storedAccrual().toPlainString();
        }));
        cases.add(case1("TC-017", "Negative credit interest", "D", "-1.36986", () ->
                stored(nci("100000", "-0.005", false))));
        cases.add(case1("TC-018", "Zero floor prevents NCI", "D", "0.00000", () ->
                stored(ctx("S", "SIMPLE", "STRAIGHT", "C", FRI, FRI.plusDays(1), "100000", "100000", single("0")))));
        cases.add(new ScenarioCase("TC-019", "NCI exemption flag", "D", "0.00000|EXEMPTED", () -> {
            CalculationResult r = InterestEngine.calculate(nci("100000", "-0.005", true));
            return r.storedAccrual().toPlainString() + "|" + r.interestType();
        }));
        cases.add(new ScenarioCase("TC-020", "No netting across balance sign", "D", "-1.36986|UNAUTHORIZED_OVERDRAFT_DETECTED", () -> {
            String nci = stored(nci("100000", "-0.005", false));
            String overdraft;
            try {
                InterestEngine.calculate(nci("-20000", "0.08", false));
                overdraft = "NO_EXCEPTION";
            } catch (DomainException ex) {
                overdraft = ex.code();
            }
            return nci + "|" + overdraft;
        }));
        cases.add(new ScenarioCase("TC-021", "Negative balance boundary", "D", "UNAUTHORIZED_OVERDRAFT_DETECTED", () -> {
            try {
                InterestEngine.calculate(nci("-20000", "0.05", false));
                return "NO_EXCEPTION";
            } catch (DomainException ex) {
                return ex.code();
            }
        }));
        cases.add(case1("TC-022", "Backdated value-dated delta", "E", "20.54794", () ->
                backdated.delta(new BackdatedRequest("ACC-001", FRI.minusDays(3), FRI, d("50000"), 3,
                        d("0.05"), "C", "RUN-TC-022", "VALUE_DATE_REPLAY")).toPlainString()));
        cases.add(case1("TC-023", "Idempotent replay protection", "E", "NO_DUPLICATE", () -> {
            BackdatedRequest request = new BackdatedRequest("ACC-001", FRI.minusDays(3), FRI, d("50000"), 3,
                    d("0.05"), "C", "RUN-TC-023", "VALUE_DATE_REPLAY");
            backdated.apply(request);
            return backdated.apply(request) == null ? "NO_DUPLICATE" : "DUPLICATE_CREATED";
        }));
        cases.add(case1("TC-024", "EOD roll-forward proof", "E", "0.00000", () ->
                reconciliation.proof(d("1000"), List.of(d("100")), List.of(d("20")), d("1120")).toPlainString()));
        cases.add(case1("TC-025", "Missing fixing fallback", "E", "PRIOR_FIXING_APPLIED", () ->
                fallback.resolve("USDTD2", FRI).status()));
        cases.add(case1("TC-026", "Maximum rate cap", "E", "0.06000", () ->
                InterestEngine.calculate(cappedContext()).appliedRate().setScale(5).toPlainString()));
        return cases;
    }

    private ScenarioCase case1(String id, String name, String category, String expected, java.util.concurrent.Callable<String> actual) {
        return new ScenarioCase(id, name, category, expected, actual);
    }

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private static BigDecimal d(String value) { return new BigDecimal(value); }

    private static LocalDate date(int year, int month, int day) { return LocalDate.of(year, month, day); }

    private static List<TierBand> hkdTiers() {
        return List.of(TierBand.simple(1, "0", "99999.99", "0.04"), TierBand.simple(2, "100000", "299999.99", "0.05"),
                TierBand.simple(3, "300000", "499999.99", "0.07"), TierBand.simple(4, "500000", MAX.toPlainString(), "0.09"));
    }

    private static List<TierBand> single(String rate) {
        return List.of(TierBand.simple(1, "0", MAX.toPlainString(), rate));
    }

    private static List<TierBand> cnyTiers() {
        return List.of(
                new TierBand(1, ZERO, d("999999.99"), ZERO, d("4999.99"), null, ZERO, d("-1"), ZERO, ZERO, BigDecimal.ONE, null),
                new TierBand(2, ZERO, d("999999.99"), d("5000"), MAX, null, ZERO, ZERO, ZERO, ZERO, BigDecimal.ONE, null),
                new TierBand(3, d("1000000"), MAX, ZERO, d("4999.99"), null, ZERO, d("-1"), d("0.0001"), ZERO, BigDecimal.ONE, null),
                new TierBand(4, d("1000000"), MAX, d("5000"), MAX, null, ZERO, ZERO, d("0.0001"), ZERO, BigDecimal.ONE, null));
    }

    private static List<TierBand> audTiers() {
        return List.of(
                new TierBand(1, ZERO, MAX, ZERO, d("499999.99"), null, d("-0.0275"), ZERO, ZERO, ZERO, BigDecimal.ONE, null),
                new TierBand(2, ZERO, MAX, d("500000"), d("1499999.99"), null, d("-0.025"), ZERO, ZERO, ZERO, BigDecimal.ONE, "AUDTD2"),
                new TierBand(3, ZERO, MAX, d("1500000"), d("2999999.99"), null, d("-0.02"), ZERO, ZERO, ZERO, BigDecimal.ONE, null),
                new TierBand(4, ZERO, MAX, d("3000000"), MAX, null, d("-0.01"), ZERO, ZERO, ZERO, BigDecimal.ONE, null));
    }

    private CalculationContext ctx(String scheme, String mode, String tierMethod, String option,
                                   LocalDate from, LocalDate to, String balance, String trb, List<TierBand> tiers) {
        return new CalculationContext("ACC-RUN", "HKD", from, to, d(balance), d(trb), ZERO, false, false, scheme,
                mode, tierMethod, option, "BRHKD0", ZERO, ZERO, ZERO, BigDecimal.ONE, tiers, Map.of(), Map.of(), null, Map.of());
    }

    private CalculationContext withOpening(CalculationContext base, String opening) {
        return new CalculationContext(base.accountId(), base.currency(), base.calculationDate(), base.nextProcessingDate(),
                base.balance(), base.trb(), d(opening), base.staff(), base.nciExempt(), base.schemeId(), base.calcMode(),
                base.tierMethod(), base.dayOption(), base.baseRateCode(), base.marginPct(), base.marginAdditive(),
                base.schemeMinRate(), base.schemeMaxRate(), base.tiers(), base.fixings(), base.fallbacks(), null, Map.of());
    }

    private CalculationContext nci(String balance, String rate, boolean exempt) {
        List<TierBand> bands = List.of(new TierBand(1, ZERO, MAX, ZERO, MAX, null, ZERO, ZERO, ZERO, d("-1"), BigDecimal.ONE, null));
        return new CalculationContext("ACC-EUR", "EUR", FRI, FRI.plusDays(1), d(balance), d(balance), ZERO,
                false, exempt, "NCI", "SIMPLE", "STRAIGHT", "C", "EURIBOR", ZERO, ZERO, d("-1"),
                BigDecimal.ONE, bands, Map.of(), Map.of(), d(rate), Map.of());
    }

    private CalculationContext usdContext() {
        TierBand tier = new TierBand(1, ZERO, MAX, ZERO, MAX, null, d("-0.0017"), ZERO, ZERO,
                d("0.00001"), d("0.001"), null);
        return new CalculationContext("ACC-USD", "USD", FRI, FRI.plusDays(1), d("100000"), d("100000"), ZERO,
                false, false, "USD-EMSA", "SIMPLE", "STRAIGHT", "C", "USDTD2", d("-0.1"), ZERO,
                d("0.00001"), d("0.001"), List.of(tier), Map.of("USDTD2", d("0.000819")), Map.of(), null, Map.of());
    }

    private CalculationContext usdCorporateContext() {
        TierBand tier = new TierBand(2, ZERO, MAX, d("20000000.01"), d("50000000"), d("0.0007371"),
                d("-0.0013"), ZERO, ZERO, d("0.00001"), BigDecimal.ONE, null);
        return new CalculationContext("ACC-CORP", "USD", FRI, FRI.plusDays(1), d("35000000"), d("35000000"), ZERO,
                false, false, "USD-CORP", "SIMPLE", "STRAIGHT", "B", "USDEMD", ZERO, ZERO, ZERO,
                BigDecimal.ONE, List.of(tier), Map.of(), Map.of(), null, Map.of());
    }

    private CalculationContext cappedContext() {
        TierBand tier = new TierBand(1, ZERO, MAX, ZERO, MAX, d("0.0475"), d("0.015"), ZERO, ZERO,
                ZERO, d("0.06"), null);
        return new CalculationContext("ACC-CAP", "HKD", FRI, FRI.plusDays(1), d("100000"), d("100000"), ZERO,
                false, false, "CAP", "SIMPLE", "STRAIGHT", "C", "BRHKD0", ZERO, ZERO, ZERO,
                d("0.06"), List.of(tier), Map.of(), Map.of(), null, Map.of());
    }

    private String stored(CalculationContext context) {
        return InterestEngine.calculate(context).storedAccrual().toPlainString();
    }

    private String rate(Map<String, BigDecimal> fixings, List<TierBand> tiers, String balance, boolean staff) {
        CalculationContext c = new CalculationContext("ACC-RUN", "CNY", FRI, FRI.plusDays(1), d(balance), d(balance),
                ZERO, staff, false, "RUN", "SIMPLE", "STRAIGHT", "C", "BRHKD0", ZERO, ZERO, ZERO,
                BigDecimal.ONE, tiers, fixings, Map.of(), null, Map.of());
        BigDecimal applied = InterestEngine.calculate(c).appliedRate();
        return applied.signum() == 0 ? "0.00000" : applied.stripTrailingZeros().toPlainString();
    }

    private String join(Map<String, BigDecimal> fixings, List<TierBand> tiers, List<String> pairs) {
        StringBuilder result = new StringBuilder();
        for (String pair : pairs) {
            String[] parts = pair.split("\\|");
            if (!result.isEmpty()) result.append("|");
            CalculationContext c = new CalculationContext("ACC-CNY", "CNY", FRI, FRI.plusDays(1), d(parts[0]), d(parts[1]),
                    ZERO, false, false, "CNY", "SIMPLE", "STRAIGHT", "B", "CNYTDR", ZERO, ZERO, ZERO,
                    BigDecimal.ONE, tiers, fixings, Map.of(), null, Map.of());
            result.append(stored(c));
        }
        return result.toString();
    }
}
