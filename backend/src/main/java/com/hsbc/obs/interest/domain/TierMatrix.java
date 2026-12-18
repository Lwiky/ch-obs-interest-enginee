package com.hsbc.obs.interest.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "INTEREST_TIER_MATRIX")
public class TierMatrix {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long tierId;
    public String schemeId;
    public int tierIndex;
    public BigDecimal trbLower;
    public BigDecimal trbUpper;
    public BigDecimal balLower;
    public BigDecimal balUpper;
    public BigDecimal baseRate;
    public BigDecimal baseSpread;
    public BigDecimal pctVariance;
    public BigDecimal bonusSpread;
    public BigDecimal minRate;
    public BigDecimal maxRate;
    public String rateOverrideCode;

    public TierMatrix() {}
}
