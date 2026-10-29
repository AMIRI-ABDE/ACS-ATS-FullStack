package com.acs.ats.entity;

import com.acs.ats.enums.PipelinePhase;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Position d'un candidat dans le pipeline pour une demande donnée (EF-4.3).
 * Trace chaque transition de phase avec auteur et horodatage.
 */
@Entity
@Table(name = "pipeline_stages", indexes = {
    @Index(name = "idx_ps_candidate", columnList = "candidate_id"),
    @Index(name = "idx_ps_request", columnList = "recruitment_request_id")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PipelineStage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recruitment_request_id", nullable = false)
    private RecruitmentRequest recruitmentRequest;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PipelinePhase phase;

    @Column(name = "entered_at", nullable = false)
    private LocalDateTime enteredAt;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by_user_id")
    private User decidedBy;
}
