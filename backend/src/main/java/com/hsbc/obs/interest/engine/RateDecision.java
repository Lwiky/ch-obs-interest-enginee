package com.hsbc.obs.interest.engine;

import java.math.BigDecimal;

public record RateDecision(BigDecimal rate, String status) {}
