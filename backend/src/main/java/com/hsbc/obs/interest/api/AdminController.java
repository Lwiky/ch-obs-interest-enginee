package com.hsbc.obs.interest.api;

import com.hsbc.obs.interest.domain.*;
import com.hsbc.obs.interest.engine.DomainException;
import com.hsbc.obs.interest.engine.TierBand;
import com.hsbc.obs.interest.engine.TierResolver;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class AdminController {
    private final AccountProfileRepository accounts;
    private final SchemeDefRepository schemes;
    private final TierMatrixRepository tiers;
    private final MarketRateFixingRepository fixings;

    public AdminController(AccountProfileRepository accounts, SchemeDefRepository schemes,
                           TierMatrixRepository tiers, MarketRateFixingRepository fixings) {
        this.accounts = accounts;
        this.schemes = schemes;
        this.tiers = tiers;
        this.fixings = fixings;
    }

    @GetMapping("/accounts")
    public List<ResourceDtos.Account> accounts() {
        return accounts.findAll().stream().map(a -> new ResourceDtos.Account(a.accountId, a.currency, a.productCode,
                a.customerGroup, a.staffInd, a.nciExemptInd, a.schemeOverrideId, a.overrideFromDate,
                a.overrideToDate, a.dayEndLedgerBalance, a.totalRelationshipBalance)).toList();
    }

    @PutMapping("/accounts/{id}")
    public AccountProfile account(@PathVariable String id, @RequestBody AccountProfile request) {
        request.accountId = id;
        return accounts.save(request);
    }

    @GetMapping("/schemes")
    public List<ResourceDtos.Scheme> schemes() {
        return schemes.findAll().stream().map(s -> new ResourceDtos.Scheme(s.schemeId, s.versionNo, s.schemeName,
                s.calcMode, s.tierMethod, s.dayOption, s.baseRateCode, s.minRate, s.maxRate)).toList();
    }

    @PostMapping("/schemes")
    public SchemeDef scheme(@RequestBody SchemeDef request) {
        if (request.minRate != null && request.maxRate != null && request.minRate.compareTo(request.maxRate) > 0) {
            throw new DomainException("INVALID_RATE_BOUNDS", "Minimum floor exceeds maximum cap");
        }
        return schemes.save(request);
    }

    @GetMapping("/schemes/{id}/tiers")
    public List<ResourceDtos.Tier> tiers(@PathVariable String id) {
        return tiers.findBySchemeIdOrderByTierIndexAsc(id).stream().map(this::toDto).toList();
    }

    @PutMapping("/schemes/{id}/tiers")
    @Transactional
    public List<ResourceDtos.Tier> replaceTiers(@PathVariable String id, @RequestBody List<TierMatrix> request) {
        List<TierBand> bands = request.stream().map(t -> new TierBand(t.tierIndex, t.trbLower, t.trbUpper,
                t.balLower, t.balUpper, t.baseRate, t.baseSpread, t.pctVariance, t.bonusSpread,
                t.minRate, t.maxRate, t.rateOverrideCode)).toList();
        TierResolver.validate(bands);
        tiers.deleteBySchemeId(id);
        return tiers.saveAll(request).stream().map(this::toDto).toList();
    }

    @GetMapping("/fixings")
    public List<ResourceDtos.Fixing> fixings() {
        return fixings.findAll().stream().map(f -> new ResourceDtos.Fixing(f.rateCode, f.fixingDate, f.tenor,
                f.appliedRate, f.status, f.fallbackRateCode)).toList();
    }

    @PutMapping("/fixings/{code}/{date}")
    public ResourceDtos.Fixing fixing(@PathVariable String code, @PathVariable LocalDate date,
                                      @RequestBody FixingUpdate request) {
        MarketRateFixing fixing = fixings.findByRateCodeAndFixingDate(code, date);
        if (fixing == null) {
            fixing = new MarketRateFixing();
            fixing.rateCode = code;
            fixing.fixingDate = date;
        }
        fixing.appliedRate = request.appliedRate();
        fixing.status = request.status();
        fixing.fallbackRateCode = request.fallbackRateCode();
        fixing.tenor = "ON";
        MarketRateFixing saved = fixings.save(fixing);
        return new ResourceDtos.Fixing(saved.rateCode, saved.fixingDate, saved.tenor, saved.appliedRate,
                saved.status, saved.fallbackRateCode);
    }

    private ResourceDtos.Tier toDto(TierMatrix t) {
        return new ResourceDtos.Tier(t.tierId, t.schemeId, t.tierIndex, t.trbLower, t.trbUpper, t.balLower,
                t.balUpper, t.baseRate, t.baseSpread, t.pctVariance, t.bonusSpread, t.minRate, t.maxRate,
                t.rateOverrideCode);
    }

    public record FixingUpdate(BigDecimal appliedRate, String status, String fallbackRateCode) {}
}
