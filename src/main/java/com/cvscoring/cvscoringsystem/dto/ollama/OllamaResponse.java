package com.cvscoring.cvscoringsystem.dto.ollama;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class OllamaResponse {

    @JsonProperty("response")
    private String response;

    @JsonProperty("done")
    private Boolean done;

    @JsonProperty("error")
    private String error;
}