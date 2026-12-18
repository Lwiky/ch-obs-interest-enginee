package com.hsbc.obs.interest.engine;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TierResolver {
    private static final BigDecimal CENT = new BigDecimal("0.01");
    private static final int MAX_TIERS = 10;

    private TierResolver() {}

    public static void validate(List<TierBand> tiers) {
        Map<String, List<TierBand>> groups = new LinkedHashMap<>();
        for (TierBand tier : tiers) {
            String key = tier.trbLower().toPlainString() + "-" + tier.trbUpper().toPlainString();
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(tier);
        }
        for (List<TierBand> group : groups.values()) {
            if (group.size() > MAX_TIERS) {
                throw new DomainException("TOO_MANY_TIERS", "A tier dimension supports at most 10 tiers");
            }
            group.sort(Comparator.comparing(TierBand::balLower));
            for (int i = 1; i < group.size(); i++) {
                TierBand previous = group.get(i - 1);
                TierBand current = group.get(i);
                if (current.balLower().compareTo(previous.balUpper()) <= 0) {
                    throw new DomainException("TIER_OVERLAP_DETECTED",
                            "Tier " + previous.tierIndex() + " overlaps tier " + current.tierIndex());
                }
                if (current.balLower().compareTo(previous.balUpper().add(CENT)) > 0) {
                    throw new DomainException("TIER_GAP_DETECTED",
                            "Gap between tier " + previous.tierIndex() + " and tier " + current.tierIndex());
                }
            }
        }
    }

    public static TierBand locate(List<TierBand> tiers, BigDecimal balance, BigDecimal trb) {
        TierBand match = null;
        for (TierBand tier : tiers) {
            boolean trbMatch = trb.compareTo(tier.trbLower()) >= 0 && trb.compareTo(tier.trbUpper()) <= 0;
            boolean balanceMatch = balance.compareTo(tier.balLower()) >= 0 && balance.compareTo(tier.balUpper()) <= 0;
            if (trbMatch && balanceMatch && (match == null || tier.tierIndex() > match.tierIndex())) match = tier;
        }
        if (match == null) {
            throw new DomainException("TIER_NOT_FOUND", "No tier matches balance " + balance + " and TRB " + trb);
        }
        return match;
    }
}
