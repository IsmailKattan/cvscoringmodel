package com.cvscoring.cvscoringsystem.service;

import com.cvscoring.cvscoringsystem.dto.result.FinalCandidateResult;
import com.cvscoring.cvscoringsystem.dto.result.FinalEvaluationResponse;
import com.cvscoring.cvscoringsystem.dto.result.SisoftOutputResponse;
import com.cvscoring.cvscoringsystem.enums.EvaluationStatus;
import com.cvscoring.cvscoringsystem.exception.CvScoringException;
import com.cvscoring.cvscoringsystem.model.EvaluationConfig;
import com.cvscoring.cvscoringsystem.model.GroupMembership;
import com.cvscoring.cvscoringsystem.repository.EvaluationConfigRepository;
import com.cvscoring.cvscoringsystem.repository.GroupMembershipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Service class for managing the second round of candidate evaluation. This class provides methods to run the second round of evaluation,
 * retrieve final results, and generate output in the format required by Sisoft.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoundTwoService {

    private final EvaluationConfigRepository configRepository;
    private final GroupMembershipRepository  membershipRepository;

    // ── run round two ───────────────────────────────────────────────────────

    /**
     * Runs the second round of candidate evaluation for the specified configuration. This method retrieves the winners from the first round,
     * ranks them, and selects the top candidates based on the configured final top count. It then updates the evaluation status to COMPLETED
     * and returns the final evaluation response.
     *
     * @param configId the ID of the evaluation configuration
     * @return a FinalEvaluationResponse containing the results of the second round of evaluation
     * @throws CvScoringException if the configuration is not found, is in an invalid state, or if there are no winners from the first round
     */
    @Transactional
    public FinalEvaluationResponse runRoundTwo(Long configId) {

        EvaluationConfig config = configRepository.findById(configId)
                .orElseThrow(() -> new CvScoringException("CONFIG_NOT_FOUND",
                        "No config found with ID: " + configId));

        if (config.getStatus() != EvaluationStatus.ROUND_TWO) {
        throw new CvScoringException("INVALID_STATUS",
                "The session must be in ROUND_TWO status — current status: "
                        + config.getStatus());
        }

        // query winners from round one
        List<GroupMembership> winners = membershipRepository
                .findByGroup_Config_IdAndIsWinnerTrueAndIsRandomFillerFalseOrderByAverageScoreDesc(configId);

        if (winners.isEmpty()) {
        throw new CvScoringException("NO_WINNERS",
                "No winners found from the first round — cannot proceed to round two");
        }

        log.info("Round 2 | config={} | winners={} | finalTopCount={}",
                configId, winners.size(), config.getFinalTopCount());

        // take only the top finalTopCount
        List<GroupMembership> topWinners = winners.stream()
                .limit(config.getFinalTopCount())
                .toList();

        // build the result with the ranks
        AtomicInteger rankCounter = new AtomicInteger(1);
        List<FinalCandidateResult> topCandidates = topWinners.stream()
                .map(m -> toFinalResult(m, rankCounter.getAndIncrement()))
                .toList();

        // update status to completed
        config.setStatus(EvaluationStatus.COMPLETED);
        config.setCompletedAt(LocalDateTime.now());
        configRepository.save(config);

        log.info("Round 2 completed | config={} | top={}", configId, topCandidates.size());

        return FinalEvaluationResponse.builder()
                .configId(config.getId())
                .positionTitle(config.getPositionTitle())
                .totalCandidatesEvaluated(config.getTotalCandidates())
                .totalGroups(config.getTotalGroups())
                .finalTopCount(config.getFinalTopCount())
                .status(config.getStatus())
                .completedAt(config.getCompletedAt())
                .topCandidates(topCandidates)
                .build();
    }

    /**
     * Retrieves the final evaluation result for the specified configuration. This method checks if the evaluation session is completed and then
     * retrieves the winners from the first round, ranks them, and returns the final evaluation response.
     *
     * @param configId the ID of the evaluation configuration
     * @return a FinalEvaluationResponse containing the final evaluation results
     * @throws CvScoringException if the configuration is not found or if the session has not been completed yet
     */
    public FinalEvaluationResponse getResult(Long configId) {

        EvaluationConfig config = configRepository.findById(configId)
                .orElseThrow(() -> new CvScoringException("CONFIG_NOT_FOUND",
                        "No config found with ID: " + configId));

        if (config.getStatus() != EvaluationStatus.COMPLETED) {
            throw new CvScoringException("NOT_COMPLETED",
                    "The session has not been completed yet — current status: " + config.getStatus());
        }

        List<GroupMembership> winners = membershipRepository
                .findByGroup_Config_IdAndIsWinnerTrueAndIsRandomFillerFalseOrderByAverageScoreDesc(configId);

        AtomicInteger rankCounter = new AtomicInteger(1);
        List<FinalCandidateResult> topCandidates = winners.stream()
                .limit(config.getFinalTopCount())
                .map(m -> toFinalResult(m, rankCounter.getAndIncrement()))
                .toList();

        return FinalEvaluationResponse.builder()
                .configId(config.getId())
                .positionTitle(config.getPositionTitle())
                .totalCandidatesEvaluated(config.getTotalCandidates())
                .totalGroups(config.getTotalGroups())
                .finalTopCount(config.getFinalTopCount())
                .status(config.getStatus())
                .completedAt(config.getCompletedAt())
                .topCandidates(topCandidates)
                .build();
    }

    /**
     * Maps a GroupMembership to a FinalCandidateResult, including the candidate's rank.
     *
     * @param m the group membership to map
     * @param rank the rank of the candidate
     * @return a FinalCandidateResult representing the candidate's final evaluation
     */
    private FinalCandidateResult toFinalResult(GroupMembership m, int rank) {
        return FinalCandidateResult.builder()
                .rank(rank)
                .candidateId(m.getCandidate().getId())
                .fullName(m.getCandidate().getFullName())
                .pdfFileName(m.getCandidate().getPdfFileName())
                .detailedScores(
                        FinalCandidateResult.DetailedScores.builder()
                        .universityAndDepartment(nullSafe(m.getScoreUniversity()))
                        .foreignLanguages(nullSafe(m.getScoreForeignLanguage()))
                        .projects(nullSafe(m.getScoreProjects()))
                        .internships(nullSafe(m.getScoreInternships()))
                        .aiCompetency(nullSafe(m.getScoreAiCompetency()))
                        .build()
                    )
                .averageScore(m.getAverageScore() != null ? m.getAverageScore() : 0.0)
                .shortEvaluation(m.getShortEvaluation())
                .build();
    }

    /**
     * Retrieves the Sisoft output for the specified configuration.
     *
     * @param configId the ID of the evaluation configuration
     * @return a SisoftOutputResponse containing the Sisoft output results
     * @throws CvScoringException if the configuration is not found or if the session has not been completed yet
     */
    public SisoftOutputResponse getSisoftOutput(Long configId) {

        EvaluationConfig config = configRepository.findById(configId)
                .orElseThrow(() -> new CvScoringException("CONFIG_NOT_FOUND",
                        "No config found with ID: " + configId));

        if (config.getStatus() != EvaluationStatus.COMPLETED) {
            throw new CvScoringException("NOT_COMPLETED",
                    "The session has not been completed yet — current status: " + config.getStatus());
        }

        List<GroupMembership> winners = membershipRepository
                .findByGroup_Config_IdAndIsWinnerTrueAndIsRandomFillerFalseOrderByAverageScoreDesc(configId);

        AtomicInteger rankCounter = new AtomicInteger(1);

        List<SisoftOutputResponse.SisoftCandidate> topCandidates = winners.stream()
                .limit(config.getFinalTopCount())
                .map(m -> toSisoftCandidate(m, rankCounter.getAndIncrement()))
                .toList();

        return SisoftOutputResponse.builder()
                .status("success")
                .processedCVCount(config.getTotalCandidates())
                .topCandidates(topCandidates)
                .build();
    }

    /**
     * Maps a GroupMembership to a SisoftOutputResponse.SisoftCandidate, including the candidate's rank.
     *
     * @param m the group membership to map
     * @param rank the rank of the candidate
     * @return a SisoftOutputResponse.SisoftCandidate representing the candidate's evaluation
     */
    private SisoftOutputResponse.SisoftCandidate toSisoftCandidate(GroupMembership m, int rank) {

        SisoftOutputResponse.SisoftDetailedScores scores = SisoftOutputResponse.SisoftDetailedScores.builder()
                .universityAndDepartment(nullSafe(m.getScoreUniversity()))
                .foreignLanguages(nullSafe(m.getScoreForeignLanguage()))
                .projects(nullSafe(m.getScoreProjects()))
                .internships(nullSafe(m.getScoreInternships()))
                .aiCompetency(nullSafe(m.getScoreAiCompetency()))
                .build();

        return SisoftOutputResponse.SisoftCandidate.builder()
                .rank(rank)
                .candidateName(m.getCandidate().getFullName())
                .pdfFileName(m.getCandidate().getPdfFileName())
                .detailedScores(scores)
                .averageScore(m.getAverageScore() != null ? m.getAverageScore() : 0.0)
                .shortEvaluation(m.getShortEvaluation())
                .build();
    }
    /**
     * Returns the integer value if it is not null, otherwise returns 0.
     *
     * @param value the integer value to check
     * @return the value if it is not null, otherwise 0
     */
    private int nullSafe(Integer value) {
        return value != null ? value : 0;
    }
}