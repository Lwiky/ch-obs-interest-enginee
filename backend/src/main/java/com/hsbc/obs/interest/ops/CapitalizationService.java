package com.hsbc.obs.interest.ops;

import com.hsbc.obs.interest.domain.PostingInstruction;
import com.hsbc.obs.interest.domain.PostingInstructionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

import static com.hsbc.obs.interest.engine.PrecisionUtils.round2;

@Service
public class CapitalizationService {
    private final PostingInstructionRepository repository;

    public CapitalizationService(PostingInstructionRepository repository) {
        this.repository = repository;
    }

    public PostingInstruction capitalize(String accountId, LocalDate periodStart, LocalDate periodEnd,
                                         BigDecimal amount, String idempotencyKey) {
        if (repository.existsByIdempotencyKey(idempotencyKey)) return null;
        PostingInstruction instruction = new PostingInstruction();
        instruction.accountId = accountId;
        instruction.periodStart = periodStart;
        instruction.periodEnd = periodEnd;
        instruction.totalInterest = round2(amount);
        instruction.postingType = "CAPITALIZE";
        instruction.idempotencyKey = idempotencyKey;
        instruction.status = "PENDING";
        repository.save(instruction);
        return instruction;
    }
}
