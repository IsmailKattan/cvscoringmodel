package com.cvscoring.cvscoringsystem.dto.result;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FinalCandidateResult {

    private final Long candidateId;

    private final int rank;

    @JsonProperty("candidateName")
    private final String fullName;

    private final String pdfFileName;

    private final DetailedScores detailedScores;

    private final double averageScore;

    private final String shortEvaluation;

    @Getter
    @Builder
    public static class DetailedScores {
        private final int universityAndDepartment;
        private final int foreignLanguages;
        private final int projects;
        private final int internships;
        private final int aiCompetency;
    }
}
