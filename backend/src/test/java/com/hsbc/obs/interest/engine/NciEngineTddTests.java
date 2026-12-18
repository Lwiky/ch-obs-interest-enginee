package com.hsbc.obs.interest.engine;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NciEngineTddTests {
    private static final LocalDate DATE = LocalDate.of(2026, 12, 4);
    private static final LocalDate NEXT = LocalDate.of(2026, 12, 5);

    private TierBand negativeBand() {
        BigDecimal negativeFloor = new BigDecimal("-1");
        return new TierBand(1, BigDecimal.ZERO, new BigDecimal("99999999999.99"), BigDecimal.ZERO, new BigDecimal("99999999999.99"),
                null, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, negativeFloor, BigDecimal.ONE, null);
    }

    private CalculationResult calculate(String balance, String rate, boolean exempt) {
        return InterestEngine.calculate(new CalculationContext("ACC-EUR", "EUR", DATE, NEXT,
                new BigDecimal(balance), new BigDecimal(balance), BigDecimal.ZERO, false, exempt,
                "SCH-NCI", "SIMPLE", "STRAIGHT", "C", "EURIBOR", BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("-1"), BigDecimal.ONE, List.of(negativeBand()),
                Map.of(), Map.of(), new BigDecimal(rate), Map.of()));
    }

    @Test
    void tc017_negative_rate_on_positive_balance_creates_nci_charge() {
        CalculationResult r = calculate("100000", "-0.005", false);
        assertThat(r.dailyFactor().toPlainString()).isEqualTo("-0.00001369863013");
        assertThat(r.storedAccrual()).isEqualByComparingTo("-1.36986");
        assertThat(r.customerCharge()).isEqualByComparingTo("1.37");
        assertThat(r.interestType()).isEqualTo("NCI");
    }

    @Test
    void tc018_zero_floor_prevents_nci() {
        CalculationContext c = new CalculationContext("ACC-EUR", "EUR", DATE, NEXT,
                new BigDecimal("100000"), new BigDecimal("100000"), BigDecimal.ZERO, false, false,
                "SCH-FLOOR", "SIMPLE", "STRAIGHT", "C", "EURIBOR", BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ONE, List.of(TierBand.simple(1, "0", "99999999999.99", "0")),
                Map.of(), Map.of(), new BigDecimal("-0.003"), Map.of());
        CalculationResult r = InterestEngine.calculate(c);
        assertThat(r.appliedRate()).isEqualByComparingTo("0.00000");
        assertThat(r.storedAccrual()).isEqualByComparingTo("0.00000");
    }

    @Test
    void tc019_nci_exemption_flag_forces_zero_rate() {
        CalculationResult r = calculate("100000", "-0.005", true);
        assertThat(r.appliedRate()).isEqualByComparingTo("0.00000");
        assertThat(r.storedAccrual()).isEqualByComparingTo("0.00000");
        assertThat(r.interestType()).isEqualTo("EXEMPTED");
        assertThat(r.appliedRateStatus()).isEqualTo("EXEMPTION_APPLIED");
    }

    @Test
    void tc020_balance_sign_transition_never_nets_nci_with_overdraft() {
        CalculationResult positiveDay = calculate("100000", "-0.005", false);
        assertThat(positiveDay.interestType()).isEqualTo("NCI");
        assertThat(positiveDay.storedAccrual()).isEqualByComparingTo("-1.36986");
        assertThatThrownBy(() -> calculate("-20000", "0.08", false))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("UNAUTHORIZED_OVERDRAFT_DETECTED");
    }

    @Test
    void tc021_negative_balance_is_rejected_before_any_accrual() {
        assertThatThrownBy(() -> calculate("-20000", "0.05", false))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("UNAUTHORIZED_OVERDRAFT_DETECTED");
    }
}
