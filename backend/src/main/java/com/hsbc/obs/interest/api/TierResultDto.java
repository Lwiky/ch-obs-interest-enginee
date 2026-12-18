package com.hsbc.obs.interest.api;

import java.math.BigDecimal;

public record TierResultDto(int tierIndex, BigDecimal lower, BigDecimal upper, BigDecimal rate) {}
