package com.cvscoring.cvscoringsystem.dto.evaluation;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GroupMembershipResponse {
    private final Long membershipId;
    private final Long candidateId;
    private final String pdfFileName;
    private final Boolean isRandomFiller;

    
    private final Integer scoreUniversity;
    private final Integer scoreForeignLanguage;
    private final Integer scoreProjects;
    private final Integer scoreInternships;
    private final Integer scoreAiCompetency;
    private final Double averageScore;
    private final Integer rankInGroup;
    private final Boolean isWinner;
    private final String shortEvaluation;
}