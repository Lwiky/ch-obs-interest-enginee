package com.hsbc.obs.interest.config;

import com.hsbc.obs.interest.domain.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static java.math.BigDecimal.valueOf;

@Component
public class DataSeeder implements CommandLineRunner {
    private static final BigDecimal MAX = new BigDecimal("99999999999.99");
    private final SchemeDefRepository schemes;
    private final TierMatrixRepository tiers;
    private final MarketRateFixingRepository fixings;
    private final AccountProfileRepository accounts;
    private final Set<String> seededTiers = new HashSet<>();
    private final Set<String> skippedSchemes = new HashSet<>();

    public DataSeeder(SchemeDefRepository schemes, TierMatrixRepository tiers,
                      MarketRateFixingRepository fixings, AccountProfileRepository accounts) {
        this.schemes = schemes;
        this.tiers = tiers;
        this.fixings = fixings;
        this.accounts = accounts;
    }

    @Override
    public void run(String... args) {
        scheme("SCH-HKD-STD-01", "HKD Standard Tier", "SIMPLE", "STRAIGHT", "C", "BRHKD0", null, null);
        tier("SCH-HKD-STD-01", 1, "0.00", "99999.99", "0.04", null, null);
        tier("SCH-HKD-STD-01", 2, "100000.00", "299999.99", "0.05", null, null);
        tier("SCH-HKD-STD-01", 3, "300000.00", "499999.99", "0.07", null, null);
        tier("SCH-HKD-STD-01", 4, "500000.00", MAX.toPlainString(), "0.09", null, null);

        scheme("SCH-HKD-MULTI-01", "HKD Multi-Step Simple", "SIMPLE", "MULTI_STEP", "C", "BRHKD0", null, null);
        multiStepTiers("SCH-HKD-MULTI-01");

        scheme("SCH-HKD-COMPOUND-01", "HKD Multi-Step Compound", "COMPOUND", "MULTI_STEP", "C", "BRHKD0", null, null);
        multiStepTiers("SCH-HKD-COMPOUND-01");

        scheme("SCH-CNY-ESSA-01", "CNY ESSA 2D Matrix", "SIMPLE", "STRAIGHT", "B", "CNYTDR", "0.0025", null);
        tierRange("SCH-CNY-ESSA-01", 1, "0", "999999.99", "0", "4999.99", null, "-1", null);
        tierRange("SCH-CNY-ESSA-01", 2, "0", "999999.99", "5000", MAX.toPlainString(), null, "0", null);
        tierRange("SCH-CNY-ESSA-01", 3, "1000000", MAX.toPlainString(), "0", "4999.99", null, "-1", "0.0001");
        tierRange("SCH-CNY-ESSA-01", 4, "1000000", MAX.toPlainString(), "5000", MAX.toPlainString(), null, "0", "0.0001");
        for (TierMatrix t : tiers.findBySchemeIdOrderByTierIndexAsc("SCH-CNY-ESSA-01")) {
            if (t.tierIndex == 1 || t.tierIndex == 3) {
                t.pctVariance = new BigDecimal("-1");
                t.baseSpread = BigDecimal.ZERO;
                tiers.save(t);
            }
        }

        scheme("SCH-HKD-STAFF-01", "HKD Staff Salary", "SIMPLE", "STRAIGHT", "C", "BRHKD0", null, null);
        tierRange("SCH-HKD-STAFF-01", 1, "0", MAX.toPlainString(), "0", "4999999.99", null, "0", "0.01");
        tierRange("SCH-HKD-STAFF-01", 2, "0", MAX.toPlainString(), "5000000", MAX.toPlainString(), null, "0", "0");

        scheme("SCH-AUD-MSA-01", "AUD MSA Tiers", "SIMPLE", "STRAIGHT", "C", "ONAUBD", null, null);
        tier("SCH-AUD-MSA-01", 1, "0", "499999.99", null, "-0.0275", null, null);
        tier("SCH-AUD-MSA-01", 2, "500000", "1499999.99", null, "-0.025", null, "AUDTD2");
        tier("SCH-AUD-MSA-01", 3, "1500000", "2999999.99", null, "-0.02", null, null);
        tier("SCH-AUD-MSA-01", 4, "3000000", MAX.toPlainString(), null, "-0.01", null, null);

        scheme("SCH-USD-EMSA-01", "USD EMSA Layered", "SIMPLE", "STRAIGHT", "C", "USDTD2", "-0.1", null);
        SchemeDef usd = schemes.findById("SCH-USD-EMSA-01").orElseThrow();
        usd.minRate = new BigDecimal("0.00001");
        usd.maxRate = new BigDecimal("0.001");
        schemes.save(usd);
        tier("SCH-USD-EMSA-01", 1, "0", MAX.toPlainString(), null, "-0.0017", null, null);

        scheme("SCH-USD-CORP-01", "USD Corporate Tiers", "SIMPLE", "STRAIGHT", "C", "USDEMD", null, null);
        tier("SCH-USD-CORP-01", 1, "0", "20000000", "0.00001", null, "0.00001");
        tier("SCH-USD-CORP-01", 2, "20000000.01", "50000000", null, "-0.0013", "0.00001");
        tier("SCH-USD-CORP-01", 3, "50000000.01", MAX.toPlainString(), null, "-0.0009", "0.00001");

        scheme("SCH-CIRCCCL07", "HKD Promotional 6%", "SIMPLE", "STRAIGHT", "C", "BRHKD0", null, null);
        tier("SCH-CIRCCCL07", 1, "0", MAX.toPlainString(), "0.06", null, null);
        scheme("CIRCCCL00", "HKD Default 4%", "SIMPLE", "STRAIGHT", "C", "BRHKD0", null, null);
        tier("CIRCCCL00", 1, "0", MAX.toPlainString(), "0.04", null, null);

        scheme("SCH-HKD-CAP-01", "HKD Capped 6%", "SIMPLE", "STRAIGHT", "C", "BRHKD0", null, null);
        SchemeDef cap = schemes.findById("SCH-HKD-CAP-01").orElseThrow();
        cap.maxRate = new BigDecimal("0.06");
        schemes.save(cap);
        tier("SCH-HKD-CAP-01", 1, "0", MAX.toPlainString(), "0.0475", "0.015", null, null);

        fixing("BRHKD0", "0.00001", null);
        fixing("HIBOR", "0.005", null);
        fixing("CNYTDR", "0.0025", null);
        fixing("ONAUBD", "0.02575", null);
        fixing("AUDTD2", "0.025034", null);
        fixing("USDTD2", "0.000819", "USDTDR");
        fixing("USDTDR", "0.00001", null);
        fixing("USDEMD", "0.0007371", null);

        account("ACC-001", "HKD", "AVA", "1", "N", "N", "SCH-HKD-STD-01", "450000", "450000", "1000");
        account("ACC-002", "HKD", "AVA", "1", "N", "N", "SCH-HKD-MULTI-01", "450000", "450000", "0");
        account("ACC-003", "HKD", "AVA", "1", "N", "N", "SCH-HKD-COMPOUND-01", "450000", "450000", "1000");
        account("ACC-CNY-01", "CNY", "CC", "3", "N", "N", "SCH-CNY-ESSA-01", "50000", "1200000", "0");
        account("ACC-STAFF-01", "HKD", "AVA", "2", "Y", "N", "SCH-HKD-STAFF-01", "500000", "500000", "0");
        account("ACC-AUD-01", "AUD", "MSA", "6", "N", "N", "SCH-AUD-MSA-01", "1000000", "1000000", "0");
        account("ACC-USD-01", "USD", "EMSA", "6", "N", "N", "SCH-USD-EMSA-01", "100000", "100000", "0");
        account("ACC-USD-02", "USD", "CORP", "1", "N", "N", "SCH-USD-CORP-01", "35000000", "35000000", "0");
        account("ACC-OVERRIDE-01", "HKD", "CC", "1", "N", "N", "SCH-CIRCCCL07", "100000", "100000", "0");
        account("ACC-NCI-01", "EUR", "AVA", "1", "N", "N", "SCH-HKD-STD-01", "100000", "100000", "0");
        account("ACC-CAP-01", "HKD", "AVA", "1", "N", "N", "SCH-HKD-CAP-01", "100000", "100000", "0");
        AccountProfile override = accounts.findById("ACC-OVERRIDE-01").orElseThrow();
        override.overrideFromDate = LocalDate.of(2026, 1, 1);
        override.overrideToDate = LocalDate.of(2026, 12, 31);
        accounts.save(override);
    }

    private void multiStepTiers(String schemeId) {
        tier(schemeId, 1, "0", "99999.99", "0.04", null, null);
        tier(schemeId, 2, "100000", "299999.99", "0.05", null, null);
        tier(schemeId, 3, "300000", "499999.99", "0.07", null, null);
        tier(schemeId, 4, "500000", MAX.toPlainString(), "0.09", null, null);
    }

    private void scheme(String id, String name, String mode, String tierMethod, String dayOption, String baseRateCode, String marginPct, String marginAdditive) {
        if (schemes.existsById(id)) return;
        SchemeDef s = new SchemeDef();
        s.schemeId = id;
        s.versionNo = 1;
        s.schemeName = name;
        s.calcMode = mode;
        s.tierMethod = tierMethod;
        s.dayOption = dayOption;
        s.baseRateCode = baseRateCode;
        s.effectiveFrom = LocalDate.of(2000, 1, 1);
        s.effectiveTo = LocalDate.of(2099, 12, 31);
        s.marginPct = marginPct == null ? BigDecimal.ZERO : new BigDecimal(marginPct);
        s.marginAdditive = marginAdditive == null ? BigDecimal.ZERO : new BigDecimal(marginAdditive);
        s.minRate = BigDecimal.ZERO;
        s.maxRate = BigDecimal.ONE;
        schemes.save(s);
    }

    private void tier(String schemeId, int index, String lower, String upper, String rate, String spread, String floor, String overrideCode) {
        tierRange(schemeId, index, "0", MAX.toPlainString(), lower, upper, rate, spread, null, floor, overrideCode);
    }

    private void tier(String schemeId, int index, String lower, String upper, String rate, String spread, String floor) {
        tier(schemeId, index, lower, upper, rate, spread, floor, null);
    }

    private void tierRange(String schemeId, int index, String trbLower, String trbUpper, String lower, String upper, String rate, String spread, String bonus) {
        tierRange(schemeId, index, trbLower, trbUpper, lower, upper, rate, spread, bonus, null, null);
    }

    private void tierRange(String schemeId, int index, String trbLower, String trbUpper, String lower, String upper, String rate, String spread, String bonus, String floor, String overrideCode) {
        if (skippedSchemes.contains(schemeId)) return;
        if (!seededTiers.contains(schemeId)) {
            seededTiers.add(schemeId);
            if (!tiers.findBySchemeIdOrderByTierIndexAsc(schemeId).isEmpty()) {
                skippedSchemes.add(schemeId);
                return;
            }
        }
        TierMatrix t = new TierMatrix();
        t.schemeId = schemeId;
        t.tierIndex = index;
        t.trbLower = new BigDecimal(trbLower);
        t.trbUpper = new BigDecimal(trbUpper);
        t.balLower = new BigDecimal(lower);
        t.balUpper = new BigDecimal(upper);
        t.baseRate = rate == null ? null : new BigDecimal(rate);
        t.baseSpread = spread == null ? BigDecimal.ZERO : new BigDecimal(spread);
        t.pctVariance = BigDecimal.ZERO;
        t.bonusSpread = bonus == null ? BigDecimal.ZERO : new BigDecimal(bonus);
        t.minRate = floor == null ? BigDecimal.ZERO : new BigDecimal(floor);
        t.maxRate = BigDecimal.ONE;
        t.rateOverrideCode = overrideCode;
        tiers.save(t);
    }

    private void fixing(String code, String rate, String fallback) {
        if (fixings.findByRateCodeAndFixingDate(code, LocalDate.of(2000, 1, 3)) != null) return;
        for (int year = 2000; year <= 2030; year++) {
            MarketRateFixing f = new MarketRateFixing();
            f.rateCode = code;
            f.fixingDate = LocalDate.of(year, 1, 3);
            f.tenor = "ON";
            f.appliedRate = new BigDecimal(rate);
            f.bidRate = f.appliedRate;
            f.offerRate = f.appliedRate;
            f.status = "ACTIVE";
            f.fallbackRateCode = fallback;
            fixings.save(f);
        }
    }

    private void account(String id, String currency, String product, String group, String staff, String nci, String scheme, String balance, String trb, String accrued) {
        if (accounts.existsById(id)) return;
        AccountProfile p = new AccountProfile();
        p.accountId = id;
        p.currency = currency;
        p.productCode = product;
        p.customerGroup = group;
        p.staffInd = staff;
        p.nciExemptInd = nci;
        p.schemeOverrideId = scheme;
        p.dayEndLedgerBalance = new BigDecimal(balance);
        p.totalRelationshipBalance = new BigDecimal(trb);
        p.openingAccruedInterest = new BigDecimal(accrued);
        accounts.save(p);
    }
}
