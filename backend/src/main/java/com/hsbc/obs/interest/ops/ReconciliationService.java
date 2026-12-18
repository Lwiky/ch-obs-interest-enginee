package com.hsbc.obs.interest.ops;

import com.hsbc.obs.interest.engine.DomainException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

import static com.hsbc.obs.interest.engine.PrecisionUtils.trunc5;

@Service
public class ReconciliationService {
    private static final BigDecimal TOLERANCE = new BigDecimal("0.00001");

    public BigDecimal proof(BigDecimal opening, List<BigDecimal> daily, List<BigDecimal> adjustments,
                            BigDecimal capitalized) {
        BigDecimal total = opening == null ? BigDecimal.ZERO : opening;
        for (BigDecimal value : daily) total = total.add(value);
        for (BigDecimal value : adjustments) total = total.add(value);
        return trunc5(total.subtract(capitalized == null ? BigDecimal.ZERO : capitalized));
    }

    public boolean assertBalanced(BigDecimal closing) {
        if (closing.abs().compareTo(TOLERANCE) > 0) {
            throw new DomainException("RECONCILIATION_BREAK", "Closing accrual break: " + closing);
        }
        return true;
    }
}
