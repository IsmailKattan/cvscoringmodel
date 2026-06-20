package com.cvscoring.cvscoringsystem.dto.candidate;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CandidateResponse {
    private final Long id;
    private final String fullName;
    private final String pdfFileName;
    private final Integer textLength;
    private final String rawText;
}