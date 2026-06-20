package com.cvscoring.cvscoringsystem.dto.candidate;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class CandidateBulkUploadResponse {
    private final Long evaluationId;
    private final Integer totalReceived;
    private final Integer uploaded;
    private final Integer skipped;
    private final Integer failed;
    private final List<CandidateUploadResult> results;
}