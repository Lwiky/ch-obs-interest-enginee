package com.hsbc.obs.interest.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTests {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void simulate_returns_frd_contract_and_persists_accrual() throws Exception {
        mockMvc.perform(post("/api/calculations/simulate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountId":"ACC-001","currency":"HKD","calculationDate":"2001-02-03",
                                 "nextProcessingDate":"2001-02-05","dayEndLedgerBalance":450000.00,
                                 "totalRelationshipBalance":450000.00,"openingAccruedInterest":1000.00000,
                                 "isStaff":false,"nciExemption":false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolvedSchemeId").value("SCH-HKD-STD-01"))
                .andExpect(jsonPath("$.dayCountMethod").value("C"))
                .andExpect(jsonPath("$.dailyRateFactor").value("0.00019178082191"))
                .andExpect(jsonPath("$.dailyAccrualStored").value(172.60273))
                .andExpect(jsonPath("$.displayAmount").value(172.60))
                .andExpect(jsonPath("$.interestType").value("CREDIT"));
    }

    @Test
    void negative_balance_is_rejected_with_overdraft_code() throws Exception {
        mockMvc.perform(post("/api/calculations/simulate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountId":"ACC-001","calculationDate":"2026-12-04",
                                 "nextProcessingDate":"2026-12-05","dayEndLedgerBalance":-20000.00,
                                 "totalRelationshipBalance":0,"openingAccruedInterest":0}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED_OVERDRAFT_DETECTED"));
    }

    @Test
    void golden_test_runner_reports_all_26_scenarios_passing() throws Exception {
        mockMvc.perform(get("/api/testcases/run"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(26))
                .andExpect(jsonPath("$.passed").value(26));
    }

    @Test
    void admin_rejects_invalid_rate_bounds() throws Exception {
        mockMvc.perform(post("/api/schemes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"schemeId":"BAD","versionNo":1,"schemeName":"Bad","calcMode":"SIMPLE",
                                 "tierMethod":"STRAIGHT","dayOption":"C","baseRateCode":"BRHKD0",
                                 "minRate":0.06,"maxRate":0.02}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RATE_BOUNDS"));
    }
}
