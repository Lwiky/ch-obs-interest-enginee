package com.hsbc.obs.interest.ops;

import com.hsbc.obs.interest.domain.*;
import com.hsbc.obs.interest.engine.DomainException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class OpsTddTests {
    private static final LocalDate DATE = LocalDate.of(2026, 12, 4);

    @Test
    void tc022_backdated_delta_accrual_is_truncated_to_five_decimals() {
        BackdatedAdjustmentService service = new BackdatedAdjustmentService(mock(AdjustmentLogRepository.class));
        BackdatedRequest request = new BackdatedRequest("ACC-001", DATE.minusDays(3), DATE,
                new BigDecimal("50000"), 3, new BigDecimal("0.05"), "C", "KEY-022", "VALUE_DATE_REPLAY");
        assertThat(service.delta(request)).isEqualByComparingTo("20.54794");
    }

    @Test
    void tc023_idempotent_replay_creates_no_duplicate_adjustment() {
        AdjustmentLogRepository repo = mock(AdjustmentLogRepository.class);
        when(repo.existsByIdempotencyKey("KEY-023")).thenReturn(true);
        BackdatedAdjustmentService service = new BackdatedAdjustmentService(repo);
        BackdatedRequest request = new BackdatedRequest("ACC-001", DATE.minusDays(3), DATE,
                new BigDecimal("50000"), 3, new BigDecimal("0.05"), "C", "KEY-023", "VALUE_DATE_REPLAY");
        assertThat(service.apply(request)).isNull();
        verify(repo, never()).save(any(AdjustmentLog.class));
    }

    @Test
    void tc024_roll_forward_reconciliation_proves_closing_balance() {
        ReconciliationService service = new ReconciliationService();
        BigDecimal closing = service.proof(new BigDecimal("1000"), List.of(new BigDecimal("100")),
                List.of(new BigDecimal("20")), new BigDecimal("1120"));
        assertThat(closing).isEqualByComparingTo("0.00000");
        assertThat(service.assertBalanced(closing)).isTrue();
        assertThatThrownBy(() -> service.assertBalanced(new BigDecimal("0.00002")))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("RECONCILIATION_BREAK");
    }

    @Test
    void tc024_capitalization_emits_idempotent_posting_instruction() {
        PostingInstructionRepository repo = mock(PostingInstructionRepository.class);
        CapitalizationService service = new CapitalizationService(repo);
        PostingInstruction instruction = service.capitalize("ACC-001", DATE, DATE.plusDays(30),
                new BigDecimal("1120.00000"), "CAP-1120");
        assertThat(instruction.totalInterest).isEqualByComparingTo("1120.00");
        assertThat(instruction.postingType).isEqualTo("CAPITALIZE");
        verify(repo).save(instruction);
    }

    @Test
    void tc025_missing_fixing_uses_prior_business_day_fallback() {
        MarketRateFixingRepository repo = mock(MarketRateFixingRepository.class);
        when(repo.findByRateCodeAndFixingDate("USDTD2", DATE)).thenReturn(null);
        MarketRateFixing prior = new MarketRateFixing();
        prior.rateCode = "USDTD2";
        prior.appliedRate = new BigDecimal("0.00001");
        prior.status = "PRIOR";
        when(repo.findFirstByRateCodeAndFixingDateLessThanEqualOrderByFixingDateDesc("USDTD2", DATE))
                .thenReturn(prior);
        MarketRateFallbackService service = new MarketRateFallbackService(repo);
        FallbackDecision decision = service.resolve("USDTD2", DATE);
        assertThat(decision.status()).isEqualTo("PRIOR_FIXING_APPLIED");
        assertThat(decision.rate()).isEqualByComparingTo("0.00001");
    }

    @Test
    void missing_fixing_without_fallback_raises_controlled_exception() {
        MarketRateFixingRepository repo = mock(MarketRateFixingRepository.class);
        MarketRateFallbackService service = new MarketRateFallbackService(repo);
        assertThatThrownBy(() -> service.resolve("UNKNOWN", DATE))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("MISSING_RATE_FIXING");
    }

    @Test
    void duplicate_capitalization_key_is_ignored() {
        PostingInstructionRepository repo = mock(PostingInstructionRepository.class);
        when(repo.existsByIdempotencyKey("CAP-DUP")).thenReturn(true);
        CapitalizationService service = new CapitalizationService(repo);
        assertThat(service.capitalize("ACC-001", DATE, DATE, BigDecimal.TEN, "CAP-DUP")).isNull();
        verify(repo, never()).save(any(PostingInstruction.class));
    }
}
