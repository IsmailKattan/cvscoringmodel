package com.cvscoring.cvscoringsystem.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cvscoring.cvscoringsystem.model.Candidate;


/**
 * Repository interface for managing Candidate entities.
 * This interface extends JpaRepository, providing CRUD operations and custom query methods for Candidate entities.
 */
public interface CandidateRepository extends JpaRepository<Candidate, Long> {

    /**
     * Finds a candidate by their PDF file name.
     *
     * @param pdfFileName the PDF file name to search for
     * @return an Optional containing the found Candidate, or empty if no candidate is found with the given PDF file name
     */
    Optional<Candidate> findByPdfFileName(String pdfFileName);

    /**
    * Checks if a candidate exists with the given PDF file name.
    *
    * @param pdfFileName the PDF file name to check for existence
    * @return true if a candidate exists with the given PDF file name, false otherwise
    */
    boolean existsByPdfFileName(String pdfFileName);

    /**
     * Retrieves all candidates ordered by their full name in ascending order.
     *
     * @return a list of all candidates ordered by full name
     */
    List<Candidate> findAllByOrderByFullNameAsc();

    /**
     * Retrieves all candidates associated with a specific evaluation configuration ID.
     *
     * @param configId the evaluation configuration ID to filter candidates
     * @return a list of candidates associated with the specified evaluation configuration ID
     */
    List<Candidate> findByEvaluationConfigId(Long configId);

    /**
     * Checks if a candidate exists with the given PDF file name and evaluation configuration ID.
     *
     * @param pdfFileName the PDF file name to check for existence
     * @param configId    the evaluation configuration ID to check for existence
     * @return true if a candidate exists with the given PDF file name and evaluation configuration ID, false otherwise
     */
    boolean existsByPdfFileNameAndEvaluationConfigId(String pdfFileName, Long configId);
}

