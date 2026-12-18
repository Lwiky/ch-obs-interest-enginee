package com.hsbc.obs.interest.engine;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class DayCount {
    private DayCount() {}

    public static int days(LocalDate from, LocalDate to, String option) {
        if ("A".equals(option)) {
            int d1 = Math.min(from.getDayOfMonth(), 30);
            int d2 = to.getDayOfMonth() == 31 && d1 < 30 ? 31 : Math.min(to.getDayOfMonth(), 30);
            return 360 * (to.getYear() - from.getYear())
                    + 30 * (to.getMonthValue() - from.getMonthValue())
                    + (d2 - d1);
        }
        return (int) ChronoUnit.DAYS.between(from, to);
    }

    public static int denominator(LocalDate date, String option) {
        return switch (option) {
            case "A", "B" -> 360;
            case "E" -> 365;
            case "C" -> date.isLeapYear() ? 366 : 365;
            default -> throw new DomainException("INVALID_DAY_OPTION", "Unsupported day option: " + option);
        };
    }

    public static BigDecimal yearFraction(BigDecimal rate, int days, int denominator) {
        return rate.multiply(BigDecimal.valueOf(days)).divide(BigDecimal.valueOf(denominator), 20, RoundingMode.HALF_UP);
    }
}
