package com.cvscoring.cvscoringsystem.service;

import com.cvscoring.cvscoringsystem.dto.ollama.CvScoreResult;
import com.cvscoring.cvscoringsystem.enums.EvaluationStatus;
import com.cvscoring.cvscoringsystem.exception.CvScoringException;
import com.cvscoring.cvscoringsystem.model.*;
import com.cvscoring.cvscoringsystem.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * Service class for managing the first round of candidate evaluation. This class provides methods to run the first round of evaluation,
 * process candidate groups, apply scores from the Ollama service, and select winners based on the scores.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoundOneService {

    private final EvaluationConfigRepository configRepository;
    private final EvaluationGroupRepository  groupRepository;
    private final GroupMembershipRepository  membershipRepository;
    private final CandidateRepository        candidateRepository;
    private final OllamaService              ollamaService;

    /**
     * Runs the first round of candidate evaluation for the specified configuration.
     *
     * @param configId the ID of the evaluation configuration
     * @throws CvScoringException if the configuration is not found or is in an invalid state
     */
    @Transactional
    public void runRoundOne(Long configId) {

        EvaluationConfig config = configRepository.findById(configId)
                .orElseThrow(() -> new CvScoringException("CONFIG_NOT_FOUND",
                        "No configuration found with ID: " + configId));

        if (config.getStatus() != EvaluationStatus.PENDING) {
            throw new CvScoringException("INVALID_STATUS",
                    "The evaluation session must be in PENDING state — current state: "
                            + config.getStatus());
        }

        List<EvaluationGroup> groups =
                groupRepository.findByConfigIdAndCompletedFalse(configId);

        if (groups.isEmpty()) {
            throw new CvScoringException("NO_GROUPS",
                    "No groups found — please create groups first");
        }

        config.setStatus(EvaluationStatus.ROUND_ONE);
        configRepository.save(config);

        log.info("Round 1 started | config={} | groups={}", configId, groups.size());

        for (EvaluationGroup group : groups) {
            try {
                processGroup(group, config);
            } catch (Exception ex) {
                config.setStatus(EvaluationStatus.FAILED);
                configRepository.save(config);
                throw new CvScoringException("GROUP_PROCESSING_FAILED",
                        "Failed to process group " + group.getGroupNumber()
                                + ": " + ex.getMessage(), ex);
            }
        }

        config.setStatus(EvaluationStatus.ROUND_TWO);
        configRepository.save(config);

        log.info("Round 1 completed | config={}", configId);
    }

    /**
     * Processes a single evaluation group.
     *
     * @param group the evaluation group to process
     * @param config the evaluation configuration
     */
    private void processGroup(EvaluationGroup group, EvaluationConfig config) {

        List<GroupMembership> memberships =
                membershipRepository.findByGroupId(group.getId());

        List<Candidate> candidates = memberships.stream()
                .map(GroupMembership::getCandidate)
                .toList();

        log.info("Processing group={} | candidates={}", group.getGroupNumber(), candidates.size());

        // scoring the group using Ollama
        List<CvScoreResult> scores =
                ollamaService.scoreGroup(candidates, config.getPositionTitle());

        // apply the scores
        applyScores(memberships, candidates, scores);

        // select winners
        selectWinners(memberships, config.getWinnersPerGroup());

        membershipRepository.saveAll(memberships);

        group.setCompleted(true);
        groupRepository.save(group);

        log.info("Group={} done | winners={}",
                group.getGroupNumber(), config.getWinnersPerGroup());
    }


    /**
     * Applies the scores from the Ollama service to the corresponding group memberships and candidates.
     * Also updates the candidate's full name if it is missing and a valid name is provided in the scores.
     *
     * @param memberships the list of group memberships to update with scores
     * @param candidates the list of candidates corresponding to the memberships
     * @param scores the list of CvScoreResult containing the scores and candidate information from Ollama
     */
    private void applyScores(List<GroupMembership> memberships,
                              List<Candidate> candidates,
                              List<CvScoreResult> scores) {

        for (CvScoreResult score : scores) {

            int index = score.getCandidateIndex();

            if (index < 0 || index >= candidates.size()) {
                log.warn("Invalid candidateIndex={} — skipping", index);
                continue;
            }

            Candidate candidate = candidates.get(index);

            GroupMembership membership = memberships.stream()
                    .filter(m -> m.getCandidate().getId().equals(candidate.getId()))
                    .findFirst()
                    .orElse(null);

            if (membership == null) {
                log.warn("No membership found for candidate id={}", candidate.getId());
                continue;
            }

            // set candidate full name if missing and we have a valid name from the scores
            if (isNameMissing(candidate.getFullName()) && isValidName(score.getFullName())) {
                candidate.setFullName(score.getFullName());
                candidateRepository.save(candidate);
            }

            // apply the scores to the membership
            membership.setScoreUniversity(score.getUniversityAndDepartment());
            membership.setScoreForeignLanguage(score.getForeignLanguages());
            membership.setScoreProjects(score.getProjects());
            membership.setScoreInternships(score.getInternships());
            membership.setScoreAiCompetency(score.getAiCompetency());
            membership.setShortEvaluation(score.getShortEvaluation());

            // calculate the average score
            double avg = (score.getUniversityAndDepartment()
                        + score.getForeignLanguages()
                        + score.getProjects()
                        + score.getInternships()
                        + score.getAiCompetency()) / 5.0;

            membership.setAverageScore(Math.round(avg * 100.0) / 100.0);

            log.debug("Scored candidate={} avg={}", candidate.getPdfFileName(), membership.getAverageScore());
        }
    }


    /**
     * Selects the winners from the group memberships based on their average scores. Only candidates that are not random fillers and have a valid average score are considered for winning. The method assigns a rank to each eligible candidate and marks the top candidates as winners according to the specified number of winners per group.
     *
     * @param memberships the list of group memberships to evaluate for winner selection
     * @param winnersPerGroup the number of winners to select from the group
     */
    private void selectWinners(List<GroupMembership> memberships, int winnersPerGroup) {

        // filter out random fillers and those without valid scores, then sort by average score descending
        List<GroupMembership> eligible = memberships.stream()
                .filter(m -> !m.getIsRandomFiller())
                .filter(m -> m.getAverageScore() != null && m.getAverageScore() > 0)
                .sorted(Comparator.comparingDouble(GroupMembership::getAverageScore).reversed())
                .toList();

        // assign rank in group
        for (int i = 0; i < eligible.size(); i++) {
            eligible.get(i).setRankInGroup(i + 1);
        }

        // select winners based on the configured number of winners per group
        int count = Math.min(winnersPerGroup, eligible.size());
        for (int i = 0; i < count; i++) {
            eligible.get(i).setIsWinner(true);
        }

        log.info("Winners selected: {}/{}", count, eligible.size());
    }

    // ── helpers ───────────────────────────────────────────────────────────────────

    /**
     * Checks if the given name is missing, which is defined as being null or blank.
     *
     * @param name the name to check
     * @return true if the name is missing, false otherwise
     */
    private boolean isNameMissing(String name) {
        return name == null || name.isBlank();
    }

    /**
     * Checks if the given name is valid, which is defined as being non-null, non-blank, and not equal to "UNKNOWN" (case-insensitive).
     *
     * @param name the name to check
     * @return true if the name is valid, false otherwise
     */
    private boolean isValidName(String name) {
        return name != null && !name.isBlank() && !name.equalsIgnoreCase("UNKNOWN");
    }
}