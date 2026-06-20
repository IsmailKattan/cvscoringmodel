package com.cvscoring.cvscoringsystem.controller;

import com.cvscoring.cvscoringsystem.dto.ApiResponse;
import com.cvscoring.cvscoringsystem.dto.evaluation.*;
import com.cvscoring.cvscoringsystem.dto.result.FinalEvaluationResponse;
import com.cvscoring.cvscoringsystem.dto.result.SisoftOutputResponse;
import com.cvscoring.cvscoringsystem.service.EvaluationService;
import com.cvscoring.cvscoringsystem.service.RoundOneService;
import com.cvscoring.cvscoringsystem.service.RoundTwoService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for managing evaluation sessions and their associated rounds.
 */
@RestController
@RequestMapping("/api/v1/evaluations")
@RequiredArgsConstructor
public class EvaluationController {

    private final EvaluationService evaluationService;
    private final RoundOneService roundOneService;
    private final RoundTwoService roundTwoService;

    /**
     * Creates a new evaluation session with the specified configuration.
     *
     * @param request the request containing the evaluation configuration
     * @return a ResponseEntity containing an ApiResponse with the created evaluation configuration
     */
    @PostMapping
    public ResponseEntity<ApiResponse<EvaluationConfigResponse>> create(
            @RequestBody EvaluationCreateRequest request) {

        EvaluationConfigResponse result = evaluationService.createEvaluation(request);
        return ResponseEntity.ok(ApiResponse.ok("Evaluation session created and groups assigned", result));
    }

    /**
     * Retrieves all evaluation sessions.
     *
     * @return a ResponseEntity containing an ApiResponse with the list of all evaluation sessions
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<EvaluationConfigResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok(evaluationService.getAllEvaluations()));
    }

    /**
     * Retrieves an evaluation session by its ID.
     *
     * @param id the ID of the evaluation session to retrieve
     * @return a ResponseEntity containing an ApiResponse with the requested evaluation session
     */
    @GetMapping("/{id:\\d+}")
    public ResponseEntity<ApiResponse<EvaluationConfigResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(evaluationService.getEvaluation(id)));
    }

    /**
     * Deletes an evaluation session by its ID.
     *
     * @param id the ID of the evaluation session to delete
     * @return a ResponseEntity containing an ApiResponse indicating the result of the delete operation
     */
    @PostMapping("/{configId:\\d+}/run-round-one")
    public ResponseEntity<ApiResponse<Void>> runRoundOne(@PathVariable Long configId) {
        roundOneService.runRoundOne(configId);
        return ResponseEntity.ok(ApiResponse.ok("Round one completed successfully", null));
    }

    /**
     * Runs the second round of evaluation for a specific evaluation session.
     *
     * @param configId the ID of the evaluation session for which to run round two
     * @return a ResponseEntity containing an ApiResponse with the result of the final evaluation
     */
    @PostMapping("/{configId:\\d+}/run-round-two")
    public ResponseEntity<ApiResponse<FinalEvaluationResponse>> runRoundTwo(
            @PathVariable Long configId) {

        FinalEvaluationResponse result = roundTwoService.runRoundTwo(configId);
        return ResponseEntity.ok(ApiResponse.ok("Final evaluation completed successfully", result));
    }

    /**
     * Retrieves the final evaluation result for a specific evaluation session.
     *
     * @param configId the ID of the evaluation session for which to retrieve the result
     * @return a ResponseEntity containing an ApiResponse with the final evaluation result
     */
    @GetMapping("/{configId:\\d+}/result")
    public ResponseEntity<ApiResponse<FinalEvaluationResponse>> getResult(
            @PathVariable Long configId) {

        return ResponseEntity.ok(ApiResponse.ok(roundTwoService.getResult(configId)));
    }

    /**
     * Retrieves the Sisoft output for a specific evaluation session.
     *
     * @param configId the ID of the evaluation session for which to retrieve the Sisoft output
     * @return a ResponseEntity containing the Sisoft output response
     */
    @GetMapping("/{configId:\\d+}/sisoft-output")
    public ResponseEntity<SisoftOutputResponse> getSisoftOutput(@PathVariable Long configId) {
        return ResponseEntity.ok(roundTwoService.getSisoftOutput(configId));
    }

    /**
     * Retrieves the status of a specific evaluation session.
     *
     * @param configId the ID of the evaluation session for which to retrieve the status
     * @return a ResponseEntity containing an ApiResponse with the evaluation status
     */
    @GetMapping("/{configId:\\d+}/status")
    public ResponseEntity<ApiResponse<EvaluationStatusResponse>> getStatus(
            @PathVariable Long configId) {
        return ResponseEntity.ok(ApiResponse.ok(evaluationService.getStatus(configId)));
    }
}