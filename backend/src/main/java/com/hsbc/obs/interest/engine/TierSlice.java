package com.hsbc.obs.interest.engine;

import java.math.BigDecimal;

public record TierSlice(int tierIndex, BigDecimal lower, BigDecimal upper, BigDecimal amount, BigDecimal factor) {}
