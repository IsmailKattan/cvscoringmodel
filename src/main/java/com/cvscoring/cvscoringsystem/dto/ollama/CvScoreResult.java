package com.cvscoring.cvscoringsystem.dto.ollama;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CvScoreResult {

    @JsonProperty("candidateIndex")
    private Integer  candidateIndex;       

    @JsonProperty("fullName")
    private String fullName;

    @JsonProperty("universityAndDepartment")
    private Integer universityAndDepartment;

    @JsonProperty("foreignLanguages")
    private Integer foreignLanguages;

    @JsonProperty("projects")
    private Integer projects;

    @JsonProperty("internships")
    private Integer internships;

    @JsonProperty("aiCompetency")
    private Integer aiCompetency;

    @JsonProperty("shortEvaluation")
    private String shortEvaluation;
}