package com.cvscoring.cvscoringsystem.dto.result;

import com.cvscoring.cvscoringsystem.enums.EvaluationStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class FinalEvaluationResponse {
    private final Long configId;
    private final String positionTitle;
    private final Integer totalCandidatesEvaluated;
    private final Integer totalGroups;
    private final Integer finalTopCount;
    private final EvaluationStatus status;
    private final LocalDateTime completedAt;
    private final List<FinalCandidateResult> topCandidates;
}