package com.cvscoring.cvscoringsystem.repository;

import com.cvscoring.cvscoringsystem.model.EvaluationConfig;
import com.cvscoring.cvscoringsystem.enums.EvaluationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repository interface for managing EvaluationConfig entities.
 * This interface extends JpaRepository, providing CRUD operations and custom query methods for EvaluationConfig entities.
 */
public interface EvaluationConfigRepository extends JpaRepository<EvaluationConfig, Long> {
   
    /**
     * Retrieves all evaluation configurations ordered by their creation date in descending order.
     *
     * @return a list of all evaluation configurations ordered by creation date
     */
    List<EvaluationConfig> findAllByOrderByCreatedAtDesc();
    
    /**
     * Retrieves all evaluation configurations with the specified status.
     *
     * @param status the evaluation status to filter by
     * @return a list of evaluation configurations with the specified status
     */
    List<EvaluationConfig> findByStatus(EvaluationStatus status);
}