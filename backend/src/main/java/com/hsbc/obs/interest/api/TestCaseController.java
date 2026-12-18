package com.hsbc.obs.interest.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/testcases")
public class TestCaseController {
    private final GoldenScenarioService service;

    public TestCaseController(GoldenScenarioService service) {
        this.service = service;
    }

    @GetMapping
    public List<ResourceDtos.Scenario> list() {
        return service.metadata();
    }

    @GetMapping("/run")
    public TestRunResponse run() {
        List<ResourceDtos.ScenarioResult> results = service.run();
        long passed = results.stream().filter(ResourceDtos.ScenarioResult::passed).count();
        return new TestRunResponse(results.size(), passed, results);
    }

    public record TestRunResponse(int total, long passed, List<ResourceDtos.ScenarioResult> results) {}
}
