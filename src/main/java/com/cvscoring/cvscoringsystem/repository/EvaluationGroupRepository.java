package com.cvscoring.cvscoringsystem.repository;

import com.cvscoring.cvscoringsystem.model.EvaluationGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repository interface for managing EvaluationGroup entities.
 * This interface extends JpaRepository, providing CRUD operations and custom query methods for EvaluationGroup entities.
 */
public interface EvaluationGroupRepository extends JpaRepository<EvaluationGroup, Long> {
    
    /**
     * Retrieves all evaluation groups associated with a specific evaluation configuration ID and marked as not completed.
     *
     * @param configId the evaluation configuration ID to filter evaluation groups
     * @return a list of evaluation groups associated with the specified evaluation configuration ID and marked as not completed
     */
    List<EvaluationGroup> findByConfigIdAndCompletedFalse(Long configId);

    /**
     * Retrieves all evaluation groups associated with a specific evaluation configuration ID, ordered by their group number in ascending order.
     *
     * @param configId the evaluation configuration ID to filter evaluation groups
     * @return a list of evaluation groups associated with the specified evaluation configuration ID, ordered by group number
     */
    List<EvaluationGroup> findByConfigIdOrderByGroupNumberAsc(Long configId);
}