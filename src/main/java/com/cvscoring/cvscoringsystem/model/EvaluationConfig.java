package com.cvscoring.cvscoringsystem.model;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.cvscoring.cvscoringsystem.enums.EvaluationStatus;

/**
 * Represents the configuration for an evaluation process in the CV scoring system.
 * This entity defines the parameters for how candidates will be evaluated across multiple rounds.
 */
@Entity
@Table(name = "evaluation_configs")
@Data 
@Builder 
@NoArgsConstructor 
@AllArgsConstructor
public class EvaluationConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "config_seq")
    @SequenceGenerator(name = "config_seq", sequenceName = "config_seq", allocationSize = 1)
    private Long id;

    /**
     * The title of the position for which candidates are being evaluated.
     * This field is used for identification and display purposes.
     */
    private String positionTitle;
    /**
     * The size of each evaluation group.
     * This field is used to determine how many candidates will be in each group for evaluation.
     */
    private Integer groupSize;
    /**
     * The number of winners selected from each evaluation group.
     * This field is used to determine how many candidates will advance to the next round.
     */
    private Integer winnersPerGroup;
    /**
     * The number of top candidates selected for the final round.
     * This field is used to determine the final list of candidates who will be considered for the position.
     */
    private Integer finalTopCount;
    /**
     * The total number of candidates participating in the evaluation process.
     * This field is used to track the overall candidate pool for the evaluation.
     */
    private Integer totalCandidates;
    /**
     * The total number of evaluation groups created based on the group size and total candidates.
     * This field is used to track how many groups will be evaluated in the process.
     */
    private Integer totalGroups;
    
    /**
     * The date and time when the evaluation configuration was created.
     * This field is used for tracking and auditing purposes.
     */
    private LocalDateTime createdAt;
    /**
     * The date and time when the evaluation process was completed.
     * This field is used for tracking and auditing purposes.
     */
    private LocalDateTime completedAt;

    /**
     * The current status of the evaluation process.
     * This field is used to track the progress of the evaluation and can have values such as
     * PENDING, ROUND_ONE, ROUND_TWO, COMPLETED, or FAILED.
     */
    @Enumerated(EnumType.STRING)
    private EvaluationStatus status;  // PENDING, ROUND_ONE, ROUND_TWO, COMPLETED, FAILED

    /**
     * The list of evaluation groups associated with this configuration.
     * This field is used to manage the groups of candidates that will be evaluated according to this configuration.
     */
    @OneToMany(mappedBy = "config", cascade = CascadeType.ALL)
    private List<EvaluationGroup> groups;
}
