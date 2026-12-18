package com.hsbc.obs.interest.ops;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BackdatedRequest(String accountId, LocalDate valueDate, LocalDate postingDate,
                               BigDecimal deltaBalance, int days, BigDecimal rate, String dayOption,
                               String idempotencyKey, String reasonCode) {}
