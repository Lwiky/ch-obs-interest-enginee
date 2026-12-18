package com.hsbc.obs.interest.api;

import com.hsbc.obs.interest.domain.*;
import com.hsbc.obs.interest.engine.DomainException;
import com.hsbc.obs.interest.ops.BackdatedAdjustmentService;
import com.hsbc.obs.interest.ops.BackdatedRequest;
import com.hsbc.obs.interest.ops.CapitalizationService;
import com.hsbc.obs.interest.ops.ReconciliationService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class LedgerController {
    private final DailyAccrualRepository accruals;
    private final AdjustmentLogRepository adjustments;
    private final PostingInstructionRepository postings;
    private final BackdatedAdjustmentService backdated;
    private final CapitalizationService capitalization;
    private final ReconciliationService reconciliation;

    public LedgerController(DailyAccrualRepository accruals, AdjustmentLogRepository adjustments,
                            PostingInstructionRepository postings, BackdatedAdjustmentService backdated,
                            CapitalizationService capitalization, ReconciliationService reconciliation) {
        this.accruals = accruals;
        this.adjustments = adjustments;
        this.postings = postings;
        this.backdated = backdated;
        this.capitalization = capitalization;
        this.reconciliation = reconciliation;
    }

    @GetMapping("/accruals")
    public List<ResourceDtos.Accrual> accruals(@RequestParam String accountId) {
        return accruals.findByAccountIdOrderByAccrualDateAsc(accountId).stream().map(a ->
                new ResourceDtos.Accrual(a.accrualId, a.accountId, a.accrualDate, a.dayEndBalance,
                        a.appliedRate, a.dailyFactor == null ? null : a.dailyFactor.toPlainString(),
                        a.accruedAmount, a.interestType, a.status)).toList();
    }

    @GetMapping("/accruals/reconciliation")
    public ResourceDtos.Reconciliation reconciliation(@RequestParam String accountId,
                                                      @RequestParam(required = false) LocalDate date) {
        LocalDate asOf = date == null ? LocalDate.now() : date;
        List<DailyAccrual> rows = accruals.findByAccountIdAndAccrualDateBetweenOrderByAccrualDateAsc(
                accountId, asOf.minusDays(60), asOf);
        BigDecimal daily = rows.stream().map(r -> r.accruedAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal adjusted = adjustments.findByAccountIdOrderByPostingDateAsc(accountId).stream()
                .map(a -> a.deltaAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal capitalized = postings.findByAccountIdOrderByPeriodStartAsc(accountId).stream()
                .filter(p -> "CAPITALIZE".equals(p.postingType))
                .map(p -> p.totalInterest).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal opening = rows.isEmpty() ? BigDecimal.ZERO : rows.get(0).dayEndBalance.multiply(BigDecimal.ZERO);
        BigDecimal closing = reconciliation.proof(opening, List.of(daily), List.of(adjusted), capitalized);
        String status = closing.abs().compareTo(new BigDecimal("0.00001")) <= 0 ? "BALANCED" : "REVIEW";
        return new ResourceDtos.Reconciliation(accountId, asOf, opening.toPlainString(), daily.toPlainString(),
                adjusted.toPlainString(), capitalized.toPlainString(), closing.toPlainString(), status);
    }

    @GetMapping("/adjustments")
    public List<ResourceDtos.Adjustment> adjustments(@RequestParam String accountId) {
        return adjustments.findByAccountIdOrderByPostingDateAsc(accountId).stream().map(a ->
                new ResourceDtos.Adjustment(a.adjustmentId, a.accountId, a.valueDate, a.postingDate,
                        a.deltaAmount, a.idempotencyKey, a.reasonCode)).toList();
    }

    @GetMapping("/postings")
    public List<ResourceDtos.Posting> postings(@RequestParam(required = false) String accountId) {
        return (accountId == null ? postings.findAll() : postings.findByAccountIdOrderByPeriodStartAsc(accountId))
                .stream().map(p -> new ResourceDtos.Posting(p.instructionId, p.accountId, p.periodStart,
                        p.periodEnd, p.totalInterest, p.postingType, p.idempotencyKey, p.status)).toList();
    }

    @PostMapping("/adjustments/backdated")
    public ResourceDtos.Adjustment backdated(@RequestBody BackdatedRequest request) {
        AdjustmentLog log = backdated.apply(request);
        if (log == null) throw new DomainException("DUPLICATE_IDEMPOTENCY_KEY", "Adjustment already posted");
        return new ResourceDtos.Adjustment(log.adjustmentId, log.accountId, log.valueDate, log.postingDate,
                log.deltaAmount, log.idempotencyKey, log.reasonCode);
    }

    @PostMapping("/postings/capitalize")
    public ResourceDtos.Posting capitalize(@RequestBody CapitalizeRequest request) {
        PostingInstruction instruction = capitalization.capitalize(request.accountId(), request.periodStart(),
                request.periodEnd(), request.amount(), request.idempotencyKey());
        if (instruction == null) throw new DomainException("DUPLICATE_IDEMPOTENCY_KEY", "Posting already emitted");
        return new ResourceDtos.Posting(instruction.instructionId, instruction.accountId, instruction.periodStart,
                instruction.periodEnd, instruction.totalInterest, instruction.postingType,
                instruction.idempotencyKey, instruction.status);
    }
}
