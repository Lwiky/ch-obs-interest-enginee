package com.hsbc.obs.interest.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface DailyAccrualRepository extends JpaRepository<DailyAccrual, Long> {
    List<DailyAccrual> findByAccountIdOrderByAccrualDateAsc(String accountId);
    List<DailyAccrual> findByAccountIdAndAccrualDateBetweenOrderByAccrualDateAsc(String accountId, LocalDate from, LocalDate to);
}
