package com.cvscoring.cvscoringsystem.exception;

import com.cvscoring.cvscoringsystem.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles CvScoringException and returns a structured error response.
     *
     * @param ex the CvScoringException to handle
     * @return a ResponseEntity containing an ApiResponse with the error details
     */
    @ExceptionHandler(CvScoringException.class)
    public ResponseEntity<ApiResponse<Void>> handleCvScoringException(CvScoringException ex) {
        log.error("CvScoringException: [{}] {}", ex.getErrorCode(), ex.getMessage());
        return ResponseEntity
                .badRequest()
                .body(ApiResponse.fail(ex.getMessage(), ex.getErrorCode()));
    }

    /**
     * Handles MaxUploadSizeExceededException and returns a structured error response.
     *
     * @param ex the MaxUploadSizeExceededException to handle
     * @return a ResponseEntity containing an ApiResponse with the error details
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        log.error("File too large: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.CONTENT_TOO_LARGE)
                .body(ApiResponse.fail("File size exceeds the maximum allowed limit", "FILE_TOO_LARGE"));
    }

    /**
     * Handles general exceptions and returns a structured error response.
     *
     * @param ex the exception to handle
     * @return a ResponseEntity containing an ApiResponse with the error details
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneral(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.fail("Unexpected error in the server", "INTERNAL_ERROR"));
    }
}