package com.cvscoring.cvscoringsystem.service;

import com.cvscoring.cvscoringsystem.dto.ollama.CvScoreResult;
import com.cvscoring.cvscoringsystem.dto.ollama.OllamaRequest;
import com.cvscoring.cvscoringsystem.dto.ollama.OllamaResponse;
import com.cvscoring.cvscoringsystem.exception.CvScoringException;
import com.cvscoring.cvscoringsystem.model.Candidate;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

/**
 * Service class for integrating with the Ollama API to score candidate CVs.
 * This class handles the construction of prompts, communication with the Ollama API,
 * and parsing of responses to extract candidate scores.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OllamaService {

    private final RestClient ollamaRestClient;
    private final ObjectMapper objectMapper;

    @Value("${ollama.model}")
    private String model;

    // ── Sending Group to Ollama ────────────────────────────────────────────────────

    /**
     * Scores a group of candidates for a given position by sending their CVs to the Ollama API.
     *
     * @param candidates    the list of candidates to be scored
     * @param positionTitle the title of the position for which the candidates are being evaluated
     * @return a list of CvScoreResult objects containing the scores and evaluations for each candidate
     */
    public List<CvScoreResult> scoreGroup(List<Candidate> candidates, String positionTitle) {

        String prompt = buildPrompt(candidates, positionTitle);

        OllamaRequest request = OllamaRequest.builder()
                .model(model)
                .prompt(prompt)
                .stream(false)
                .build();

        log.info("Sending {} candidate(s) to Ollama | position: {}",
                candidates.size(), positionTitle);

        OllamaResponse response = callOllama(request);

        return parseResponse(response.getResponse(), candidates.size());
    }

    // ── Building the Prompt ────────────────────────────────────────────────────────

    /**
     * Constructs a prompt for the Ollama API based on the provided candidates and position title.
     *
     * @param candidates    the list of candidates whose CVs will be included in the prompt
     * @param positionTitle the title of the position for which the candidates are being evaluated
     * @return a string representing the constructed prompt to be sent to Ollama
     */
    private String buildPrompt(List<Candidate> candidates, String positionTitle) {

        StringBuilder sb = new StringBuilder();

        sb.append("You are a JSON generator. Output only a JSON array. No text before or after.\n\n");
        sb.append("Position: ").append(positionTitle).append("\n\n");
        sb.append("Score each CV below. Return a JSON array with exactly ")
                .append(candidates.size()).append(" object(s).\n\n");

        sb.append("Each object MUST have these exact keys:\n");
        sb.append("candidateIndex (integer starting from 0)\n");
        sb.append("fullName (string extracted from CV)\n");
        sb.append("universityAndDepartment (integer 1-100)\n");
        sb.append("foreignLanguages (integer 1-100)\n");
        sb.append("projects (integer 1-100)\n");
        sb.append("internships (integer 1-100)\n");
        sb.append("aiCompetency (integer 1-100)\n");
        sb.append("shortEvaluation (string, 2-3 sentences)\n\n");

        for (int i = 0; i < candidates.size(); i++) {
            sb.append("=== CV ").append(i).append(" ===\n");
            sb.append(candidates.get(i).getRawText().trim());
            sb.append("\n\n");
        }

        sb.append("JSON array output:\n");

        return sb.toString();
    }

    /**
     * Calls the Ollama API with the specified request.
     *
     * @param request the request to be sent to Ollama
     * @return the response from Ollama
     */
    private OllamaResponse callOllama(OllamaRequest request) {
        try {
            OllamaResponse response = ollamaRestClient.post()
                    .uri("/api/generate")
                    .body(request)
                    .retrieve()
                    .body(OllamaResponse.class);

            if (response == null) {
                throw new CvScoringException("OLLAMA_NULL_RESPONSE",
                        "Ollama returned null response");
            }

            if (response.getError() != null && !response.getError().isBlank()) {
                throw new CvScoringException("OLLAMA_ERROR",
                        "Error from Ollama: " + response.getError());
            }

            if (response.getDone() != null && !response.getDone()) {
                throw new CvScoringException("OLLAMA_INCOMPLETE",
                        "Ollama did not complete the processing");
            }

            log.info("Ollama responded successfully");
            return response;

        } catch (RestClientException ex) {
            throw new CvScoringException("OLLAMA_CONNECTION_ERROR",
                    "Failed to connect to Ollama: " + ex.getMessage(), ex);
        }
    }

    /**
     * Parses the response from the Ollama API into a list of CvScoreResult objects.
     *
     * @param rawResponse the raw response string from Ollama
     * @param expectedCount the expected number of results
     * @return a list of CvScoreResult objects
     */
    private List<CvScoreResult> parseResponse(String rawResponse, int expectedCount) {

        if (rawResponse == null || rawResponse.isBlank()) {
            throw new CvScoringException("OLLAMA_EMPTY_RESPONSE",
                    "Ollama returned an empty response");
        }
        System.out.println("Ollama raw response: " + rawResponse);
        String cleaned = cleanJson(rawResponse);
        log.debug("Cleaned Ollama response: {}", cleaned);

        try {
            List<CvScoreResult> results = objectMapper.readValue(
                    cleaned, new TypeReference<List<CvScoreResult>>() {});

            if (results == null || results.isEmpty()) {
                throw new CvScoringException("OLLAMA_EMPTY_ARRAY",
                        "Ollama returned an empty array after cleaning");
            }

            if (results.size() != expectedCount) {
                log.warn("Expected {} result(s) but Ollama returned {} — proceeding",
                        expectedCount, results.size());
            }

            results.forEach(this::clampScores);
            return results;

        } catch (CvScoringException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to parse Ollama response:\n{}", cleaned);
            throw new CvScoringException("OLLAMA_PARSE_ERROR",
                    "Failed to parse Ollama response: " + ex.getMessage(), ex);
        }
    }

    /**
     * Cleans the raw JSON response from Ollama by removing markdown and extracting the valid JSON array.
     *
     * @param raw the raw response string from Ollama
     * @return the cleaned JSON string
     */
    private String cleanJson(String raw) {
        String cleaned = raw.trim();

        if (cleaned.contains("```")) {
            cleaned = cleaned.replaceAll("(?s)```json\\s*", "")
                    .replaceAll("(?s)```\\s*", "")
                    .trim();
        }

        // first try: response is already a valid array
        String extracted = extractFirstValidArray(cleaned);
        if (extracted != null) return extracted;

        // second try: Object with keys "0", "1", ...
        if (cleaned.startsWith("{")) {
            String converted = convertIndexedObjectToArray(cleaned);
            extracted = extractFirstValidArray(converted);
            if (extracted != null) return extracted;
        }

        // third try: The model returned the content without [ ]
        if (!cleaned.startsWith("[")) {
            cleaned = "[" + cleaned + "]";
            extracted = extractFirstValidArray(cleaned);
            if (extracted != null) return extracted;
        }

        log.warn("Could not extract valid array — returning cleaned as-is");
        return cleaned;
    }

// ── Extract First Valid JSON Array from Text ─────────────────────────────────────

    /**
     * Extracts the first valid JSON array from the given text that matches the expected structure for candidate scores.
     *
     * @param text the input text to search for a JSON array
     * @return the extracted JSON array as a string, or null if no valid array is found
     */
    private String extractFirstValidArray(String text) {

        int searchFrom = 0;

        while (true) {
            int start = text.indexOf('[', searchFrom);
            if (start == -1) break;

            // find the matching closing bracket, accounting for nested brackets and strings
            int end = findMatchingBracket(text, start);
            if (end == -1) {
                searchFrom = start + 1;
                continue;
            }

            String candidate = text.substring(start, end + 1);

            // validate that this candidate is a JSON array of objects with the expected structure
            if (isValidCvArray(candidate)) {
                log.info("Extracted valid JSON array from response (start={}, end={})", start, end);
                return candidate;
            }

            searchFrom = start + 1;
        }

        return null;
    }

// ── Finding the End of a JSON Array while Accounting for Nesting ─────────────────────────────────

    /**
     * Finds the index of the matching closing bracket for a JSON array or object, accounting for nested structures and strings.
     *
     * @param text      the input text containing the JSON
     * @param openIndex the index of the opening bracket ('[' or '{')
     * @return the index of the matching closing bracket (']' or '}'), or -1 if no match is found
     */
    private int findMatchingBracket(String text, int openIndex) {
        int depth = 0;
        boolean inString = false;
        boolean escape = false;

        for (int i = openIndex; i < text.length(); i++) {
            char c = text.charAt(i);

            if (escape) {
                escape = false;
                continue;
            }

            if (c == '\\' && inString) {
                escape = true;
                continue;
            }

            if (c == '"') {
                inString = !inString;
                continue;
            }

            if (inString) continue;

            if (c == '[' || c == '{') depth++;
            else if (c == ']' || c == '}') {
                depth--;
                if (depth == 0) return i;
            }
        }

        return -1;
    }

// ── Check that the Array Contains Objects with the Required Fields ───────────────────

    /**
     * Validates that the given JSON string is an array of objects, where each object contains the required fields for candidate scoring.
     *
     * @param json the JSON string to validate
     * @return true if the JSON is a valid array of candidate score objects, false otherwise
     */
    private boolean isValidCvArray(String json) {
        try {
            var nodes = objectMapper.readTree(json);
            if (!nodes.isArray() || nodes.isEmpty()) return false;

            // Check that the first element contains the required fields
            var first = nodes.get(0);
            return first.has("candidateIndex") && first.has("universityAndDepartment");

        } catch (Exception ex) {
            return false;
        }
    }

// ── Convert {"0":{...}, "1":{...}} to [{...}, {...}] ──────────────────────────

    /**
     * Converts a JSON string representing an object with indexed keys (e.g., {"0": {...}, "1": {...}}) into a JSON array string (e.g., [{...}, {...}]).
     *
     * @param objectJson the input JSON string with indexed object structure
     * @return a JSON string representing an array of the values from the input object, or the original string if conversion fails
     */
    private String convertIndexedObjectToArray(String objectJson) {
        try {
            var mapType = objectMapper.getTypeFactory()
                    .constructMapType(java.util.TreeMap.class, String.class, Object.class);

            java.util.TreeMap<String, Object> map = objectMapper.readValue(objectJson, mapType);
            java.util.List<Object> values = new java.util.ArrayList<>(map.values());

            return objectMapper.writeValueAsString(values);

        } catch (Exception ex) {
            log.warn("Could not convert indexed object to array — returning as-is");
            return objectJson;
        }
    }

    /**
     * Ensures that the scores in the given CvScoreResult are within the valid range of 1-100.
     *
     * @param r the CvScoreResult to clamp
     */
    private void clampScores(CvScoreResult r) {
        r.setUniversityAndDepartment(clamp(r.getUniversityAndDepartment()));
        r.setForeignLanguages(clamp(r.getForeignLanguages()));
        r.setProjects(clamp(r.getProjects()));
        r.setInternships(clamp(r.getInternships()));
        r.setAiCompetency(clamp(r.getAiCompetency()));
    }

    /**
    * Clamps an integer score to be within the range of 1 to 100.
    *
    * @param score the input score to clamp
    * @return the clamped score, guaranteed to be between 1 and 100 inclusive
    */
    private int clamp(int score) {
        return Math.max(1, Math.min(100, score));
    }
}