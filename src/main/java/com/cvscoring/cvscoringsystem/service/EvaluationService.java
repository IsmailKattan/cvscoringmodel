package com.cvscoring.cvscoringsystem.service;

import com.cvscoring.cvscoringsystem.dto.evaluation.*;
import com.cvscoring.cvscoringsystem.enums.EvaluationStatus;
import com.cvscoring.cvscoringsystem.exception.CvScoringException;
import com.cvscoring.cvscoringsystem.model.*;
import com.cvscoring.cvscoringsystem.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Service class for managing evaluations and their related operations.
 * This class provides methods for creating evaluation sessions, building groups, retrieving evaluation details, and checking evaluation status.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EvaluationService {

    private final EvaluationConfigRepository configRepository;
    private final EvaluationGroupRepository groupRepository;
    private final GroupMembershipRepository membershipRepository;
    private final CandidateRepository candidateRepository;

    // ── creating evaluation ────────────────────────────────────────────────────────

    /**
     * Creates a new evaluation session with the specified request.
     *
     * @param request the evaluation creation request
     * @return the response containing the created evaluation config and groups
     */
    @Transactional
    public EvaluationConfigResponse createEvaluation(EvaluationCreateRequest request) {

        validateRequest(request);

        // retrieve candidates by IDs
        List<Candidate> candidates = candidateRepository.findAllById(request.getCandidateIds());

        if (candidates.isEmpty()) {
            throw new CvScoringException("NO_CANDIDATES",
                    "No candidates found for the specified IDs");
        }

        int total = candidates.size();
        int groupSize = request.getGroupSize();

        // calculate total groups needed
        int totalGroups = (int) Math.ceil((double) total / groupSize);

        // create evaluation config first to get its ID for candidate association
        EvaluationConfig config = EvaluationConfig.builder()
                .positionTitle(request.getPositionTitle())
                .groupSize(groupSize)
                .winnersPerGroup(request.getWinnersPerGroup())
                .finalTopCount(request.getFinalTopCount())
                .totalCandidates(total)
                .totalGroups(totalGroups)
                .status(EvaluationStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        EvaluationConfig savedConfig = configRepository.save(config);

        // build and save groups with memberships
        List<EvaluationGroup> groups = buildGroups(savedConfig, candidates, groupSize);
        groupRepository.saveAll(groups);

        log.info("Created evaluation config id={} with {} groups for {} candidates",
                savedConfig.getId(), totalGroups, total);

        return toConfigResponse(savedConfig, groups);
    }


    // ── building groups ───────────────────────────────────────────────────────────

    /**
     * Builds evaluation groups for the specified evaluation config and candidates.
     *
     * @param config     the evaluation config
     * @param candidates the list of candidates to be grouped
     * @param groupSize  the size of each group
     * @return a list of created evaluation groups with memberships
     */
    private List<EvaluationGroup> buildGroups(EvaluationConfig config,
                                               List<Candidate> candidates,
                                               int groupSize) {
        // shuffle candidates randomly
        List<Candidate> shuffled = new ArrayList<>(candidates);
        Collections.shuffle(shuffled);

        List<EvaluationGroup> groups = new ArrayList<>();
        int total = shuffled.size();

        for (int g = 0; g < config.getTotalGroups(); g++) {
            int from = g * groupSize;
            int to = Math.min(from + groupSize, total);
            List<Candidate> groupCandidates = new ArrayList<>(shuffled.subList(from, to));

            boolean isLastGroup = (g == config.getTotalGroups() - 1);
            boolean needsFiller = isLastGroup && groupCandidates.size() < groupSize;

            List<Candidate> fillers = new ArrayList<>();
            if (needsFiller) {
                fillers = pickRandomFillers(shuffled, from, groupSize - groupCandidates.size());
                log.info("Last group needs {} filler(s)", fillers.size());
            }

            EvaluationGroup group = EvaluationGroup.builder()
                    .groupNumber(g + 1)
                    .completed(false)
                    .config(config)
                    .build();

            List<GroupMembership> memberships = new ArrayList<>();

            // original members
            for (Candidate c : groupCandidates) {
                memberships.add(buildMembership(c, group, false));
            }

            // the fillers
            for (Candidate c : fillers) {
                memberships.add(buildMembership(c, group, true));
            }

            group.setMemberships(memberships);
            groups.add(group);
        }

        return groups;
    }

    /**
     * Builds evaluation groups for the specified evaluation config and candidates.
     *
     * @param configId the ID of the evaluation config
     * @return the response containing the built groups
     */
    @Transactional
    public EvaluationConfigResponse buildGroupsForConfig(Long configId) {

        EvaluationConfig config = configRepository.findById(configId)
                .orElseThrow(() -> new CvScoringException("CONFIG_NOT_FOUND",
                        "No config found with ID: " + configId));

        if (config.getStatus() != EvaluationStatus.PENDING) {
            throw new CvScoringException("INVALID_STATUS",
                    "The evaluation session is not in PENDING status — current status: " + config.getStatus());
        }

        List<Candidate> candidates = candidateRepository.findByEvaluationConfigId(configId);

        if (candidates.isEmpty()) {
            throw new CvScoringException("NO_CANDIDATES",
                    "No candidates found for this evaluation session");
        }

        validateGroupConfig(config, candidates.size());

        int totalGroups = (int) Math.ceil((double) candidates.size() / config.getGroupSize());
        config.setTotalGroups(totalGroups);
        config.setTotalCandidates(candidates.size());
        configRepository.save(config);

        List<EvaluationGroup> groups = buildGroups(config, candidates, config.getGroupSize());
        groupRepository.saveAll(groups);

        log.info("Built {} groups for config={}", totalGroups, configId);

        return toConfigResponse(config, groups);
    }

    private void validateGroupConfig(EvaluationConfig config, int totalCandidates) {
        if (config.getGroupSize() < 2) {
            throw new CvScoringException("INVALID_GROUP_SIZE",
                    "The evaluation group size must be at least 2");
        }
        if (config.getWinnersPerGroup() >= config.getGroupSize()) {
            throw new CvScoringException("INVALID_WINNERS_VS_GROUP",
                    "The number of winners per group must be less than the group size");
        }
        if (config.getFinalTopCount() > totalCandidates) {
            throw new CvScoringException("INVALID_FINAL_TOP",
                    "The number of final winners must be less than or equal to the number of candidates");
        }
    }

    // ── picking random fillers from previous groups ─────────────────────────────

    /**
     * Picks random filler candidates from the already assigned ones (except the last group).
     *
     * @param shuffled       the list of shuffled candidates
     * @param lastGroupStart the starting index of the last group in the shuffled list
     * @param count          the number of fillers needed
     * @return a list of randomly picked filler candidates
     */
    private List<Candidate> pickRandomFillers(List<Candidate> shuffled, int lastGroupStart, int count) {
        // pick random candidates from the already assigned ones (except the last group)
        List<Candidate> pool = new ArrayList<>(shuffled.subList(0, lastGroupStart));
        Collections.shuffle(pool);
        return pool.subList(0, Math.min(count, pool.size()));
    }

    // ── building group memberships ─────────────────────────────────────────────────────

    /**
     * Builds a GroupMembership entity for the given candidate and group.
     *
     * @param candidate the candidate to be associated with the group
     * @param group     the evaluation group to which the candidate will be assigned
     * @param isFiller  a boolean indicating whether the candidate is a random filler
     * @return a GroupMembership entity representing the association between the candidate and the group
     */
    private GroupMembership buildMembership(Candidate candidate, EvaluationGroup group, boolean isFiller) {
        return GroupMembership.builder()
                .candidate(candidate)
                .group(group)
                .isRandomFiller(isFiller)
                .isWinner(false)
                .build();
    }

    // ── queries ────────────────────────────────────────────────────────────────

    /**
     * Retrieves a candidate by their ID.
     *
     * @param id the ID of the candidate to retrieve
     * @return the CandidateResponse DTO representing the requested candidate
     * @throws CvScoringException if no candidate is found with the given ID
     */
    public EvaluationConfigResponse getEvaluation(Long configId) {
        EvaluationConfig config = configRepository.findById(configId)
                .orElseThrow(() -> new CvScoringException("CONFIG_NOT_FOUND",
                        "No evaluation session found with ID: " + configId));

        List<EvaluationGroup> groups = groupRepository.findByConfigIdOrderByGroupNumberAsc(configId);
        return toConfigResponse(config, groups);
    }

    /**
     * Retrieves all evaluation sessions.
     *
     * @return a list of EvaluationConfigResponse DTOs representing all evaluation sessions
     */
    public List<EvaluationConfigResponse> getAllEvaluations() {
        return configRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(c -> toConfigResponse(c, groupRepository.findByConfigIdOrderByGroupNumberAsc(c.getId())))
                .toList();
    }

    /**
     * Retrieves the status of an evaluation session.
     *
     * @param configId the ID of the evaluation config
     * @return the response containing the evaluation status
     */
    public EvaluationStatusResponse getStatus(Long configId) {

        EvaluationConfig config = configRepository.findById(configId)
                .orElseThrow(() -> new CvScoringException("CONFIG_NOT_FOUND",
                        "No evaluation session found with ID: " + configId));

        int totalGroups     = config.getTotalGroups();
        int completedGroups = (int) groupRepository
                .findByConfigIdOrderByGroupNumberAsc(configId)
                .stream()
                .filter(EvaluationGroup::getCompleted)
                .count();

        int progressPercent = switch (config.getStatus()) {
            case PENDING    -> 0;
            case ROUND_ONE  -> totalGroups > 0
                    ? (int) ((completedGroups / (double) totalGroups) * 70)
                    : 10;
            case ROUND_TWO  -> 80;
            case COMPLETED  -> 100;
            case FAILED     -> -1;
        };

        String statusLabel = switch (config.getStatus()) {
            case PENDING   -> "Waiting to start";
            case ROUND_ONE -> "Round 1 — Evaluating groups (%d/%d)".formatted(completedGroups, totalGroups);
            case ROUND_TWO -> "Round 2 — Selecting top candidates";
            case COMPLETED -> "Evaluation complete";
            case FAILED    -> "Evaluation failed";
        };

        return EvaluationStatusResponse.builder()
                .configId(configId)
                .status(config.getStatus())
                .statusLabel(statusLabel)
                .progressPercent(Math.max(0, progressPercent))
                .totalGroups(totalGroups)
                .completedGroups(completedGroups)
                .build();
    }

    // ── Validation ────────────────────────────────────────────────────────────────

    /**
     * Validates the evaluation creation request.
     *
     * @param request the evaluation creation request to validate
     * @throws CvScoringException if any validation rule is violated
     */
    private void validateRequest(EvaluationCreateRequest request) {

        if (request.getGroupSize() < 2) {
            throw new CvScoringException("INVALID_GROUP_SIZE",
                    "The group size must be at least 2");
        }

        if (request.getWinnersPerGroup() < 1) {
            throw new CvScoringException("INVALID_WINNERS",
                    "The number of winners per group must be at least 1");
        }

        if (request.getWinnersPerGroup() >= request.getGroupSize()) {
            throw new CvScoringException("INVALID_WINNERS_VS_GROUP",
                    "The number of winners per group must be less than the group size");
        }

        if (request.getFinalTopCount() < 1) {
            throw new CvScoringException("INVALID_FINAL_TOP",
                    "The number of final winners must be at least 1");
        }

        if (request.getPositionTitle() == null || request.getPositionTitle().isBlank()) {
            throw new CvScoringException("INVALID_POSITION",
                    "The position title must be specified");
        }
    }

    // ── Mappers ───────────────────────────────────────────────────────────────────

    /**
     * Converts an EvaluationConfig entity and its associated groups into an EvaluationConfigResponse DTO.
     *
     * @param config the EvaluationConfig entity
     * @param groups the list of associated EvaluationGroup entities
     * @return the EvaluationConfigResponse DTO
     */
    private EvaluationConfigResponse toConfigResponse(EvaluationConfig config,
                                                       List<EvaluationGroup> groups) {
        return EvaluationConfigResponse.builder()
                .id(config.getId())
                .positionTitle(config.getPositionTitle())
                .groupSize(config.getGroupSize())
                .winnersPerGroup(config.getWinnersPerGroup())
                .finalTopCount(config.getFinalTopCount())
                .totalCandidates(config.getTotalCandidates())
                .totalGroups(config.getTotalGroups())
                .status(config.getStatus())
                .createdAt(config.getCreatedAt())
                .groups(groups.stream().map(this::toGroupResponse).toList())
                .build();
    }

    /**
     * Converts an EvaluationGroup entity into an EvaluationGroupResponse DTO.
     *
     * @param group the EvaluationGroup entity to convert
     * @return the EvaluationGroupResponse DTO
     */
    private EvaluationGroupResponse toGroupResponse(EvaluationGroup group) {
        List<GroupMembership> memberships = group.getMemberships() != null
                ? group.getMemberships()
                : membershipRepository.findByGroupId(group.getId());

        return EvaluationGroupResponse.builder()
                .groupId(group.getId())
                .groupNumber(group.getGroupNumber())
                .completed(group.getCompleted())
                .members(memberships.stream().map(this::toMembershipResponse).toList())
                .build();
    }

    /**
     * Converts a GroupMembership entity into a GroupMembershipResponse DTO.
     *
     * @param m the GroupMembership entity to convert
     * @return the GroupMembershipResponse DTO
     */
    private GroupMembershipResponse toMembershipResponse(GroupMembership m) {
        return GroupMembershipResponse.builder()
                .membershipId(m.getId())
                .candidateId(m.getCandidate().getId())
                .pdfFileName(m.getCandidate().getPdfFileName())
                .isRandomFiller(m.getIsRandomFiller())
                .scoreUniversity(m.getScoreUniversity())
                .scoreForeignLanguage(m.getScoreForeignLanguage())
                .scoreProjects(m.getScoreProjects())
                .scoreInternships(m.getScoreInternships())
                .scoreAiCompetency(m.getScoreAiCompetency())
                .averageScore(m.getAverageScore())
                .rankInGroup(m.getRankInGroup())
                .isWinner(m.getIsWinner())
                .shortEvaluation(m.getShortEvaluation())
                .build();
    }
}