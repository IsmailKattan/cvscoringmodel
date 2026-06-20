package com.cvscoring.cvscoringsystem.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * A generic API response wrapper that standardizes the structure of responses sent to clients.
 *
 * @param <T> the type of the data included in the response
 */
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL) 
public class ApiResponse<T> {

    
    private final Boolean success;
    private final String message;
    private final T data;
    private final ErrorDetail error;

    @Builder.Default
    private final LocalDateTime timestamp = LocalDateTime.now();

    // --- Success factories ---

    /**
     * Creates a successful ApiResponse with the provided data.
     *
     * @param data the data to include in the response
     * @param <T>  the type of the data
     * @return an ApiResponse indicating success with the provided data
     */
    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .build();
    }

    /**
     * Creates a successful ApiResponse with the provided message and data.
     *
     * @param message the success message to include in the response
     * @param data    the data to include in the response
     * @param <T>     the type of the data
     * @return an ApiResponse indicating success with the provided message and data
     */
    public static <T> ApiResponse<T> ok(String message, T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .build();
    }

    // --- Error factories ---

    /**
     * Creates an error ApiResponse with the provided message and code.
     *
     * @param message the error message to include in the response
     * @param code    the error code to include in the response
     * @param <T>     the type of the data
     * @return an ApiResponse indicating failure with the provided message and code
     */
    public static <T> ApiResponse<T> fail(String message, String code) {
        return ApiResponse.<T>builder()
                .success(false)
                .error(ErrorDetail.of(code, message))
                .build();
    }

    /**
     * Creates an error ApiResponse with the provided message, code, and details.
     *
     * @param message the error message to include in the response
     * @param code    the error code to include in the response
     * @param details the details of the error to include in the response
     * @param <T>     the type of the data
     * @return an ApiResponse indicating failure with the provided message, code, and details
     */
    public static <T> ApiResponse<T> fail(String message, String code, Object details) {
        return ApiResponse.<T>builder()
                .success(false)
                .error(ErrorDetail.of(code, message, details))
                .build();
    }

    // --- Nested error detail ---

    /**
     * A nested class representing the details of an error in the ApiResponse.
     */
    @Getter
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ErrorDetail {
        private final String code;
        private final String message;
        private final Object details; 

        /**
         * Creates an ErrorDetail instance with the provided code and message.
         *
         * @param code    the error code
         * @param message the error message
         * @return an ErrorDetail instance with the provided code and message
         */
        public static ErrorDetail of(String code, String message) {
            return ErrorDetail.builder().code(code).message(message).build();
        }

        /**
         * Creates an ErrorDetail instance with the provided code, message, and details.
         *
         * @param code    the error code
         * @param message the error message
         * @param details the details of the error
         * @return an ErrorDetail instance with the provided code, message, and details
         */
        public static ErrorDetail of(String code, String message, Object details) {
            return ErrorDetail.builder().code(code).message(message).details(details).build();
        }
    }
}