package com.cvscoring.cvscoringsystem.enums;

public enum EvaluationStatus {
    /**
     * The evaluation process has not started yet.
     */
    PENDING,       
    /**
     * The evaluation is currently in the first round.
     */
    ROUND_ONE,     
    /**
     * The evaluation is currently in the second round.
     */
    ROUND_TWO,     
    /**
     * The evaluation process has been completed successfully.
     */
    COMPLETED,     
    /**
     * The evaluation process has failed or was terminated prematurely.
     */
    FAILED         
}
