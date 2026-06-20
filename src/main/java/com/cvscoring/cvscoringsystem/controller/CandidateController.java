package com.cvscoring.cvscoringsystem.controller;

import com.cvscoring.cvscoringsystem.dto.ApiResponse;
import com.cvscoring.cvscoringsystem.dto.candidate.*;
import com.cvscoring.cvscoringsystem.service.CandidateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST controller for managing candidates.
 */
@RestController
@RequestMapping("/api/v1/candidates")
@RequiredArgsConstructor
public class CandidateController {

    /**
     * Service for handling candidate-related operations.
     */
    private final CandidateService candidateService;

    /**
     * Handles the upload of multiple candidate files along with associated parameters.
     *
     * @param files            the list of files to be uploaded
     * @param positionTitle    the title of the position for which candidates are being uploaded
     * @param groupSize        the size of each group for candidate evaluation
     * @param winnersPerGroup  the number of winners to select from each group
     * @param finalTopCount    the total number of top candidates to select after evaluation
     * @return a ResponseEntity containing an ApiResponse with the result of the upload operation
     */
    @PostMapping("/upload")
    public ResponseEntity<ApiResponse<CandidateBulkUploadResponse>> upload(
            @RequestPart("files") List<MultipartFile> files,
            @RequestPart("positionTitle") String positionTitle,
            @RequestPart("groupSize") String groupSize,
            @RequestPart("winnersPerGroup") String winnersPerGroup,
            @RequestPart("finalTopCount") String finalTopCount) {

        CandidateBulkUploadResponse result = candidateService.uploadMany(
                files,
                positionTitle,
                Integer.parseInt(groupSize),
                Integer.parseInt(winnersPerGroup),
                Integer.parseInt(finalTopCount)
        );

        return ResponseEntity.ok(ApiResponse.ok("Files processed successfully", result));
    }

    /**
     * Retrieves all candidates.
     *
     * @return a ResponseEntity containing an ApiResponse with the list of all candidates
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<CandidateResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok(candidateService.getAllCandidates()));
    }

    /**
     * Retrieves a candidate by their ID.
     *
     * @param id the ID of the candidate to retrieve
     * @return a ResponseEntity containing an ApiResponse with the requested candidate
     */
    @GetMapping("/{id:\\d+}")
    public ResponseEntity<ApiResponse<CandidateResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(candidateService.getCandidateById(id)));
    }

    /**
     * Deletes a candidate by their ID.
     *
     * @param id the ID of the candidate to delete
     * @return a ResponseEntity containing an ApiResponse indicating the result of the delete operation
     */
    @DeleteMapping("/{id:\\d+}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        candidateService.deleteCandidate(id);
        return ResponseEntity.ok(ApiResponse.ok("Candidate deleted successfully", null));
    }
}