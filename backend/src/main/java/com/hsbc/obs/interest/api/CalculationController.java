package com.hsbc.obs.interest.api;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/calculations")
public class CalculationController {
    private final CalculationApiService service;

    public CalculationController(CalculationApiService service) {
        this.service = service;
    }

    @PostMapping("/simulate")
    public SimulationResponse simulate(@RequestBody SimulationRequest request) {
        return service.simulate(request);
    }
}
