package com.cvscoring.cvscoringsystem.model;


import java.util.List;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents an evaluation round in the CV scoring system.
 * Each round is associated with a specific evaluation configuration and contains multiple candidates being evaluated.
 */
@Entity
@Table(name = "evaluation_rounds")
@Data 
@Builder 
@NoArgsConstructor 
@AllArgsConstructor
public class EvaluationGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "round_seq")
    @SequenceGenerator(name = "round_seq", sequenceName = "round_seq", allocationSize = 1)
    private Long id;

    /**
     * The number of the evaluation round (e.g., 1 for the first round, 2 for the second round, etc.).
     * This field is used to track the progression of candidates through multiple rounds of evaluation.
     */
    private Integer groupNumber;
    /**
     * The status of the evaluation round, indicating whether it is currently active, completed, or pending.
     * This field is used to manage the workflow of the evaluation process and determine which rounds are currently being evaluated.
     */          
    private Boolean completed;        

    /**
     * The evaluation configuration associated with this round. This field is used to link the round to its specific evaluation parameters and settings.
     */
    @ManyToOne
    @JoinColumn(name = "config_id")
    private EvaluationConfig config;

    /**
     * The list of candidates that are part of this evaluation round. This field is used to track which candidates are being evaluated in each round and to manage their progression through the evaluation process.
     */
    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL)
    private List<GroupMembership> memberships;
}