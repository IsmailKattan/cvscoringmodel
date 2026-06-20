package com.cvscoring.cvscoringsystem.dto.evaluation;

import com.cvscoring.cvscoringsystem.enums.EvaluationStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class EvaluationStatusResponse {
    private final Long configId;
    private final EvaluationStatus status;
    private final String statusLabel;
    private final int progressPercent;
    private final int totalGroups;
    private final int completedGroups;
}