package com.hsbc.obs.interest.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "ACCOUNT_INTEREST_PROFILE")
public class AccountProfile {
    @Id
    public String accountId;
    public String currency;
    public String productCode;
    public String customerGroup;
    public String staffInd;
    public String nciExemptInd;
    public String schemeOverrideId;
    public LocalDate overrideFromDate;
    public LocalDate overrideToDate;
    public BigDecimal dayEndLedgerBalance;
    public BigDecimal totalRelationshipBalance;
    public BigDecimal openingAccruedInterest;

    public AccountProfile() {}
}
