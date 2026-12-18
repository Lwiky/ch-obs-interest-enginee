package com.hsbc.obs.interest.api;

import com.hsbc.obs.interest.domain.*;
import com.hsbc.obs.interest.engine.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class CalculationApiService {
    private final AccountProfileRepository accounts;
    private final SchemeDefRepository schemes;
    private final TierMatrixRepository tiers;
    private final MarketRateFixingRepository fixings;
    private final DailyAccrualRepository accruals;

    public CalculationApiService(AccountProfileRepository accounts, SchemeDefRepository schemes,
                                 TierMatrixRepository tiers, MarketRateFixingRepository fixings,
                                 DailyAccrualRepository accruals) {
        this.accounts = accounts;
        this.schemes = schemes;
        this.tiers = tiers;
        this.fixings = fixings;
        this.accruals = accruals;
    }

    public SimulationResponse simulate(SimulationRequest request) {
        AccountProfile profile = accounts.findById(request.accountId())
                .orElseThrow(() -> new DomainException("ACCOUNT_NOT_FOUND", "Unknown account " + request.accountId()));
        LocalDate date = request.calculationDate() == null ? LocalDate.now() : request.calculationDate();
        LocalDate next = request.nextProcessingDate() == null ? date.plusDays(1) : request.nextProcessingDate();
        String schemeId = resolveScheme(profile, date);
        SchemeDef scheme = schemes.findById(schemeId)
                .orElseThrow(() -> new DomainException("SCHEME_NOT_FOUND", "Unknown scheme " + schemeId));
        List<TierBand> bands = tiers.findBySchemeIdOrderByTierIndexAsc(schemeId).stream().map(this::toBand).toList();
        Map<String, BigDecimal> fixingMap = fixingMap(date);
        Map<String, String> fallbackMap = new HashMap<>();
        for (MarketRateFixing fixing : fixings.findAll()) {
            if (fixing.fallbackRateCode != null) fallbackMap.put(fixing.rateCode, fixing.fallbackRateCode);
        }
        BigDecimal balance = request.dayEndLedgerBalance() == null ? profile.dayEndLedgerBalance : request.dayEndLedgerBalance();
        BigDecimal trb = request.totalRelationshipBalance() == null ? profile.totalRelationshipBalance : request.totalRelationshipBalance();
        BigDecimal opening = request.openingAccruedInterest() == null ? profile.openingAccruedInterest : request.openingAccruedInterest();
        CalculationContext context = new CalculationContext(profile.accountId, profile.currency, date, next,
                balance, trb, opening, "Y".equals(profile.staffInd) || request.isStaff(),
                "Y".equals(profile.nciExemptInd) || request.nciExemption(), schemeId, scheme.calcMode,
                scheme.tierMethod, scheme.dayOption, scheme.baseRateCode, scheme.marginPct, scheme.marginAdditive,
                scheme.minRate, scheme.maxRate, bands, fixingMap, fallbackMap, null, Map.of());

        CalculationResult result = InterestEngine.calculate(context);
        persist(result, balance);
        return toResponse(result);
    }

    private void persist(CalculationResult result, BigDecimal balance) {
        DailyAccrual row = new DailyAccrual();
        row.accountId = result.accountId();
        row.accrualDate = result.calculationDate();
        row.dayEndBalance = balance;
        row.appliedRate = result.appliedRate();
        row.dailyFactor = result.dailyFactor();
        row.accruedAmount = result.storedAccrual();
        row.interestType = result.interestType();
        row.status = "POSTED";
        accruals.save(row);
    }

    private String resolveScheme(AccountProfile profile, LocalDate date) {
        boolean overrideActive = profile.overrideFromDate != null && profile.overrideToDate != null
                && !date.isBefore(profile.overrideFromDate) && !date.isAfter(profile.overrideToDate);
        if (overrideActive && profile.schemeOverrideId != null) return profile.schemeOverrideId;
        if ("CC".equals(profile.productCode)) return "CIRCCCL00";
        return profile.schemeOverrideId;
    }

    private Map<String, BigDecimal> fixingMap(LocalDate date) {
        Map<String, MarketRateFixing> latest = new HashMap<>();
        for (MarketRateFixing fixing : fixings.findAll()) {
            if (fixing.fixingDate.isAfter(date)) continue;
            MarketRateFixing current = latest.get(fixing.rateCode);
            if (current == null || fixing.fixingDate.isAfter(current.fixingDate)) latest.put(fixing.rateCode, fixing);
        }
        Map<String, BigDecimal> result = new HashMap<>();
        latest.forEach((code, fixing) -> result.put(code, fixing.appliedRate));
        return result;
    }

    private TierBand toBand(TierMatrix tier) {
        return new TierBand(tier.tierIndex, tier.trbLower, tier.trbUpper, tier.balLower, tier.balUpper,
                tier.baseRate, tier.baseSpread, tier.pctVariance, tier.bonusSpread, tier.minRate,
                tier.maxRate, tier.rateOverrideCode);
    }

    private SimulationResponse toResponse(CalculationResult r) {
        TierBand tier = r.locatedTier();
        return new SimulationResponse(r.accountId(), r.calculationDate(), r.schemeId(), r.dayCountMethod(),
                r.daysInYear(), r.elapsedDays(), r.tierMethod(), r.calcMode(),
                new TierResultDto(tier.tierIndex(), tier.balLower(), tier.balUpper(), r.appliedRate()),
                r.tierSlices().stream().map(s -> new SliceResultDto(s.tierIndex(), s.lower(), s.upper(),
                        s.amount(), s.factor().toPlainString())).toList(),
                r.appliedRate().toPlainString(), r.dailyFactor().toPlainString(), r.rawAmount().toPlainString(),
                r.storedAccrual(), r.displayAmount(), r.customerCharge(), r.interestType(),
                r.reconciliationStatus(), r.appliedRateStatus());
    }
}
