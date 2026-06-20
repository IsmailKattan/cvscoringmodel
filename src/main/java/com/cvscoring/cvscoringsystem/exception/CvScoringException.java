package com.cvscoring.cvscoringsystem.exception;

import lombok.Getter;

/**
 * Custom exception class for handling errors in the CV scoring system.
 * This exception includes an error code and a message, and can optionally include a cause.
 */
@Getter
public class CvScoringException extends RuntimeException {

    private final String errorCode;

    /**
     * Constructs a new CvScoringException with the specified error code and message.
     *
     * @param errorCode the error code associated with this exception
     * @param message   the detail message for this exception
     */
    public CvScoringException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    /**
     * Constructs a new CvScoringException with the specified error code, message, and cause.
     *
     * @param errorCode the error code associated with this exception
     * @param message   the detail message for this exception
     * @param cause     the cause of this exception (can be null)
     */
    public CvScoringException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
}