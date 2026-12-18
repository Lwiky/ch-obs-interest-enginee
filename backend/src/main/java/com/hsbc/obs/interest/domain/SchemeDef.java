package com.hsbc.obs.interest.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "INTEREST_SCHEME_DEF", uniqueConstraints = @UniqueConstraint(columnNames = {"scheme_id", "version_no"}))
public class SchemeDef {
    @Id
    public String schemeId;
    public int versionNo;
    public String schemeName;
    public String calcMode;
    public String tierMethod;
    public String dayOption;
    public String baseRateCode;
    public LocalDate effectiveFrom;
    public LocalDate effectiveTo;
    public BigDecimal marginPct;
    public BigDecimal marginAdditive;
    public BigDecimal minRate;
    public BigDecimal maxRate;

    public SchemeDef() {}
}
