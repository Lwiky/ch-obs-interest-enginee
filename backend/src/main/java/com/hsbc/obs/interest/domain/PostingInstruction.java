package com.hsbc.obs.interest.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "INTEREST_POSTING_INSTRUCTION")
public class PostingInstruction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long instructionId;
    public String accountId;
    public LocalDate periodStart;
    public LocalDate periodEnd;
    public BigDecimal totalInterest;
    public String postingType;
    @Column(unique = true)
    public String idempotencyKey;
    public String status;

    public PostingInstruction() {}
}
