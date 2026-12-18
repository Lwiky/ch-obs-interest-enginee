package com.hsbc.obs.interest.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "INTEREST_ADJUSTMENT_LOG")
public class AdjustmentLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long adjustmentId;
    public String accountId;
    public LocalDate valueDate;
    public LocalDate postingDate;
    public BigDecimal originalAccrual;
    public BigDecimal revisedAccrual;
    public BigDecimal deltaAmount;
    @Column(unique = true)
    public String idempotencyKey;
    public String reasonCode;

    public AdjustmentLog() {}
}
