package com.hsbc.obs.interest.api;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SimulationRequest(String accountId, String currency, LocalDate calculationDate,
                                LocalDate nextProcessingDate, BigDecimal dayEndLedgerBalance,
                                BigDecimal totalRelationshipBalance, BigDecimal openingAccruedInterest,
                                boolean isStaff, boolean nciExemption) {}
