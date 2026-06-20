package com.cvscoring.cvscoringsystem.dto.evaluation;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class EvaluationGroupResponse {
    private final Long groupId;
    private final Integer groupNumber;
    private final Boolean completed;
    private final List<GroupMembershipResponse> members;
}