package com.hsbc.obs.interest.engine;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PrecisionUtils {
    private PrecisionUtils() {}

    public static BigDecimal trunc(BigDecimal value, int scale) {
        return value.setScale(scale, RoundingMode.DOWN);
    }

    public static BigDecimal trunc14(BigDecimal value) {
        return trunc(value, 14);
    }

    public static BigDecimal trunc5(BigDecimal value) {
        return trunc(value, 5);
    }

    public static BigDecimal round2(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }
}
