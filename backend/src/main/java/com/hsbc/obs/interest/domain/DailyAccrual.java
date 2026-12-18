package com.hsbc.obs.interest.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "DAILY_ACCRUAL_LEDGER")
public class DailyAccrual {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long accrualId;
    public String accountId;
    public LocalDate accrualDate;
    public BigDecimal dayEndBalance;
    public BigDecimal appliedRate;
    public BigDecimal dailyFactor;
    public BigDecimal accruedAmount;
    public String interestType;
    public String status;

    public DailyAccrual() {}
}
