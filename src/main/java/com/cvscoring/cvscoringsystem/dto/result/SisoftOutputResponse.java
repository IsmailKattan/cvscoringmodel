package com.cvscoring.cvscoringsystem.dto.result;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class SisoftOutputResponse {

    @JsonProperty("status")
    private final String status;

    @JsonProperty("processedCVCount")
    private final int processedCVCount;

    @JsonProperty("topCandidates")
    private final List<SisoftCandidate> topCandidates;

    @Getter
    @Builder
    public static class SisoftCandidate {

        @JsonProperty("rank")
        private final int rank;

        @JsonProperty("candidateName")
        private final String candidateName;

        @JsonProperty("pdfFileName")
        private final String pdfFileName;

        @JsonProperty("detailedScores")
        private final SisoftDetailedScores detailedScores;

        @JsonProperty("averageScore")
        private final double averageScore;

        @JsonProperty("shortEvaluation")
        private final String shortEvaluation;
    }

    @Getter
    @Builder
    public static class SisoftDetailedScores {

        @JsonProperty("universityAndDepartment")
        private final int universityAndDepartment;

        @JsonProperty("foreignLanguages")
        private final int foreignLanguages;

        @JsonProperty("projects")
        private final int projects;

        @JsonProperty("internships")
        private final int internships;

        @JsonProperty("aiCompetency")
        private final int aiCompetency;
    }
}