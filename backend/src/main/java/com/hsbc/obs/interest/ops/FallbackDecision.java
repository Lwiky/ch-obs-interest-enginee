package com.hsbc.obs.interest.ops;

import java.math.BigDecimal;

public record FallbackDecision(BigDecimal rate, String status) {}
