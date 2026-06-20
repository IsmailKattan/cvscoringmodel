package com.cvscoring.cvscoringsystem.service;

import com.cvscoring.cvscoringsystem.dto.candidate.*;
import com.cvscoring.cvscoringsystem.enums.EvaluationStatus;
import com.cvscoring.cvscoringsystem.exception.CvScoringException;
import com.cvscoring.cvscoringsystem.model.Candidate;
import com.cvscoring.cvscoringsystem.model.EvaluationConfig;
import com.cvscoring.cvscoringsystem.repository.CandidateRepository;
import com.cvscoring.cvscoringsystem.repository.EvaluationConfigRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Service class for managing candidates and their related operations.
 * This class provides methods for uploading candidate files, retrieving candidates, and deleting candidates.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CandidateService {

    private final CandidateRepository candidateRepository;
    private final PdfExtractionService pdfExtractionService;
    private final EvaluationConfigRepository evaluationConfigRepository;
    private final EvaluationService evaluationService;   

    /**
     * Handles the upload of multiple candidate files along with associated parameters.
     *
     * @param files            the list of files to be uploaded
     * @param positionTitle    the title of the position for which candidates are being uploaded
     * @param groupSize        the size of each group for candidate evaluation
     * @param winnersPerGroup  the number of winners to select from each group
     * @param finalTopCount    the total number of top candidates to select after evaluation
     * @return a CandidateBulkUploadResponse containing the result of the upload operation
     */
    public CandidateBulkUploadResponse uploadMany(List<MultipartFile> files,
                                                   String positionTitle,
                                                   int groupSize,
                                                   int winnersPerGroup,
                                                   int finalTopCount) {
        if (files == null || files.isEmpty()) {
            throw new CvScoringException("NO_FILES", "No files were uploaded");
        }

        // create evaluation config first to get its ID for candidate association
        EvaluationConfig config = EvaluationConfig.builder()
                .positionTitle(positionTitle)
                .groupSize(groupSize)
                .winnersPerGroup(winnersPerGroup)
                .finalTopCount(finalTopCount)
                .status(EvaluationStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        EvaluationConfig savedConfig = evaluationConfigRepository.save(config);

        // upload files and associate them with the config
        List<CandidateUploadResult> results = new ArrayList<>();
        int uploaded = 0, skipped = 0, failed = 0;

        for (MultipartFile file : files) {
            CandidateUploadResult result = processSingleFile(file, savedConfig);
            results.add(result);

            switch (result.getStatus()) {
                case "UPLOADED" -> uploaded++;
                case "SKIPPED"  -> skipped++;
                default         -> failed++;
            }
        }

        // update the total candidates count in the evaluation config
        savedConfig.setTotalCandidates(uploaded);
        evaluationConfigRepository.save(savedConfig);

        // try to build groups automatically if we have at least one uploaded candidate
        if (uploaded > 0) {
            try {
                evaluationService.buildGroupsForConfig(savedConfig.getId());
                log.info("Groups built automatically for config={}", savedConfig.getId());
            } catch (Exception ex) {
                // log the error but don't fail the whole upload process if group building fails
                log.error("Failed to build groups for config={}: {}", savedConfig.getId(), ex.getMessage());
            }
        }

        log.info("Upload done | config={} | uploaded={} skipped={} failed={}",
                savedConfig.getId(), uploaded, skipped, failed);

        return CandidateBulkUploadResponse.builder()
                .evaluationId(savedConfig.getId())
                .totalReceived(files.size())
                .uploaded(uploaded)
                .skipped(skipped)
                .failed(failed)
                .results(results)
                .build();
    }
    // ── Uploading single file ───────────────────────────────────────────────────────────

    /**
     * Processes a single uploaded file, extracting text and saving it as a Candidate entity.
     *
     * @param file   the uploaded file to process
     * @param config the EvaluationConfig to associate with the candidate
     * @return a CandidateUploadResult indicating the outcome of the processing
     */
    private CandidateUploadResult processSingleFile(MultipartFile file, EvaluationConfig config) {
        String fileName = file.getOriginalFilename();

        // check for duplicate file in the same evaluation config
        boolean existsInConfig = candidateRepository
                .existsByPdfFileNameAndEvaluationConfigId(fileName, config.getId());

        if (existsInConfig) {
            log.warn("Duplicate file in config={}: {}", config.getId(), fileName);
            return CandidateUploadResult.builder()
                    .pdfFileName(fileName)
                    .status("SKIPPED")
                    .reason("The file has already been uploaded in this session")
                    .build();
        }

        try {
            String rawText = pdfExtractionService.extractText(file);

            Candidate candidate = Candidate.builder()
                    .pdfFileName(fileName)
                    .rawText(rawText)
                    .textLength(rawText.length())
                    .evaluationConfig(config)
                    .build();

            Candidate saved = candidateRepository.save(candidate);
            log.info("Saved candidate id={} file={}", saved.getId(), fileName);

            return CandidateUploadResult.builder()
                    .id(saved.getId())
                    .pdfFileName(saved.getPdfFileName())
                    .textLength(saved.getTextLength())
                    .status("UPLOADED")
                    .build();

        } catch (CvScoringException ex) {
            log.error("Failed to process file {}: {}", fileName, ex.getMessage());
            return CandidateUploadResult.builder()
                    .pdfFileName(fileName)
                    .status("FAILED")
                    .reason(ex.getMessage())
                    .build();
        }
    }
    // ── queries ───────────────────────────────────────────────────────────────

    /**
     * Retrieves all candidates.
     *
     * @return a list of CandidateResponse DTOs representing all candidates
     */
    public List<CandidateResponse> getAllCandidates() {
        return candidateRepository.findAllByOrderByFullNameAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Retrieves a candidate by their ID.
     *
     * @param id the ID of the candidate to retrieve
     * @return the CandidateResponse DTO representing the requested candidate
     * @throws CvScoringException if no candidate is found with the given ID
     */
    public CandidateResponse getCandidateById(Long id) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new CvScoringException("CANDIDATE_NOT_FOUND",
                        "No candidate found with ID: " + id));
        return toResponse(candidate);
    }

    /**
     * Deletes a candidate by their ID.
     *
     * @param id the ID of the candidate to delete
     * @throws CvScoringException if no candidate is found with the given ID
     */
    public void deleteCandidate(Long id) {
        if (!candidateRepository.existsById(id)) {
            throw new CvScoringException("CANDIDATE_NOT_FOUND",
                    "No candidate found with ID: " + id);
        }
        candidateRepository.deleteById(id);
        log.info("Deleted candidate id={}", id);
    }

    // ── mapper ──────────────────────────────────────────────────────────────────

    /**
     * Converts a Candidate entity to a CandidateResponse DTO.
     *
     * @param c the Candidate entity to convert
     * @return the converted CandidateResponse DTO
     */
    private CandidateResponse toResponse(Candidate c) {
        return CandidateResponse.builder()
                .id(c.getId())
                .fullName(c.getFullName())
                .pdfFileName(c.getPdfFileName())
                .textLength(c.getTextLength())
                .rawText(c.getRawText())
                .build();
    }
}