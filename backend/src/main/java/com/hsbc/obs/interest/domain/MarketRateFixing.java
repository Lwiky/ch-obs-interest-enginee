package com.hsbc.obs.interest.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "MARKET_RATE_FIXING", uniqueConstraints = @UniqueConstraint(columnNames = {"rate_code", "fixing_date"}))
public class MarketRateFixing {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String rateCode;
    public LocalDate fixingDate;
    public String tenor;
    public BigDecimal bidRate;
    public BigDecimal offerRate;
    public BigDecimal appliedRate;
    public String status;
    public String fallbackRateCode;

    public MarketRateFixing() {}
}
