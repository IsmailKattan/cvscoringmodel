package com.cvscoring.cvscoringsystem.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a candidate in the CV scoring system.
 */
@Entity
@Table(name = "candidates")
@Data 
@Builder 
@NoArgsConstructor 
@AllArgsConstructor
public class Candidate {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "candidate_seq")
    @SequenceGenerator(name = "candidate_seq", sequenceName = "candidate_seq", allocationSize = 1)
    private Long id;

    /**
     * The full name of the candidate. This field is used for identification and display purposes.
     */
    private String fullName;
    /**
     * The email address of the candidate. This field is used for communication and notifications.
     */
    private String pdfFileName;
    /**
     * The length of the text extracted from the candidate's CV. This field is used for evaluation and scoring purposes.
     */
    private Integer textLength;

    /**
     * The raw text extracted from the candidate's CV. This field is used for evaluation and scoring purposes.
     * It is stored as a CLOB (Character Large Object) in the database to accommodate
     * large amounts of text data that may be present in CVs.
     */
    @Column(columnDefinition = "CLOB")
    private String rawText;

    /**
     * Indicates whether the candidate is a random filler used to complete evaluation groups.
     * This field is used to differentiate between real candidates and filler entries in the evaluation process.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "config_id")
    private EvaluationConfig evaluationConfig;

}
