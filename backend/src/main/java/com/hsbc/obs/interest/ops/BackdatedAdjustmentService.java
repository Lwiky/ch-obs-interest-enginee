package com.hsbc.obs.interest.ops;

import com.hsbc.obs.interest.domain.AdjustmentLog;
import com.hsbc.obs.interest.domain.AdjustmentLogRepository;
import com.hsbc.obs.interest.engine.DayCount;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static com.hsbc.obs.interest.engine.PrecisionUtils.trunc14;
import static com.hsbc.obs.interest.engine.PrecisionUtils.trunc5;

@Service
public class BackdatedAdjustmentService {
    private final AdjustmentLogRepository repository;

    public BackdatedAdjustmentService(AdjustmentLogRepository repository) {
        this.repository = repository;
    }

    public BigDecimal delta(BackdatedRequest request) {
        int denominator = DayCount.denominator(request.postingDate(), request.dayOption());
        BigDecimal factor = trunc14(request.rate().divide(BigDecimal.valueOf(denominator), 20, RoundingMode.HALF_UP));
        return trunc5(request.deltaBalance().multiply(BigDecimal.valueOf(request.days())).multiply(factor));
    }

    public AdjustmentLog apply(BackdatedRequest request) {
        if (repository.existsByIdempotencyKey(request.idempotencyKey())) return null;
        AdjustmentLog log = new AdjustmentLog();
        log.accountId = request.accountId();
        log.valueDate = request.valueDate();
        log.postingDate = request.postingDate();
        log.originalAccrual = BigDecimal.ZERO.setScale(5);
        log.revisedAccrual = delta(request);
        log.deltaAmount = log.revisedAccrual;
        log.idempotencyKey = request.idempotencyKey();
        log.reasonCode = request.reasonCode();
        repository.save(log);
        return log;
    }
}
