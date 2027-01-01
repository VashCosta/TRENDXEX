package com.trendvex.backend.controller;

import com.trendvex.backend.dto.ExperimentRequest;
import com.trendvex.backend.dto.ExperimentResponse;
import com.trendvex.backend.service.ExperimentPlanningService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/experiments")
public class ExperimentController {

    private final ExperimentPlanningService experimentService;

    public ExperimentController(ExperimentPlanningService experimentService) {
        this.experimentService = experimentService;
    }

    @GetMapping
    public List<ExperimentResponse> list() {
        return experimentService.listExperiments();
    }

    @PostMapping
    public ExperimentResponse create(@Valid @RequestBody ExperimentRequest request) {
        return experimentService.createExperiment(request);
    }

    @PostMapping("/{id}/start")
    public ExperimentResponse start(@PathVariable("id") String id) {
        return experimentService.startExperiment(id);
    }
}
