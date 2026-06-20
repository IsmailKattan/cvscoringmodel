package com.cvscoring.cvscoringsystem.dto.ollama;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class OllamaRequest {

    @JsonProperty("model")
    private final String model;

    @JsonProperty("prompt")
    private final String prompt;

    @JsonProperty("stream")
    private final Boolean stream;

    @JsonProperty("format")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private final String format;  
}