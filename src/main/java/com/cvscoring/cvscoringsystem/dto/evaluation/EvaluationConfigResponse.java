package com.cvscoring.cvscoringsystem.dto.evaluation;

import com.cvscoring.cvscoringsystem.enums.EvaluationStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class EvaluationConfigResponse {
    private final Long id;
    private final String positionTitle;
    private final Integer groupSize;
    private final Integer winnersPerGroup;
    private final Integer finalTopCount;
    private final Integer totalCandidates;
    private final Integer totalGroups;
    private final EvaluationStatus status;
    private final LocalDateTime createdAt;
    private final List<EvaluationGroupResponse> groups;
}