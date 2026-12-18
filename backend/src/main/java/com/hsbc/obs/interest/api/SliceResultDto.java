package com.hsbc.obs.interest.api;

import java.math.BigDecimal;

public record SliceResultDto(int tierIndex, BigDecimal lower, BigDecimal upper, BigDecimal amount, String factor) {}
