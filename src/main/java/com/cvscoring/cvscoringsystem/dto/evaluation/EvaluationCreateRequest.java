package com.cvscoring.cvscoringsystem.dto.evaluation;

import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EvaluationCreateRequest {
    private String positionTitle;
    private Integer groupSize;        
    private Integer winnersPerGroup;
    private Integer finalTopCount;
    private List<Long> candidateIds;
}