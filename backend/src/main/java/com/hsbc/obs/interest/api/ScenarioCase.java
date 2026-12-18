package com.hsbc.obs.interest.api;

import java.util.concurrent.Callable;

public record ScenarioCase(String id, String name, String category, String expected,
                           Callable<String> actual) {}
