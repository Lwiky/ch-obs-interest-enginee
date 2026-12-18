package com.hsbc.obs.interest.api;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CapitalizeRequest(String accountId, LocalDate periodStart, LocalDate periodEnd,
                                BigDecimal amount, String idempotencyKey) {}
