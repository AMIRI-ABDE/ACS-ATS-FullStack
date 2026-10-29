package com.acs.ats.entity;

import com.acs.ats.enums.Priority;
import com.acs.ats.enums.RequestStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Demande de recrutement (EF-2.1 à EF-2.4).
 * Soumise par un département, contient une fiche de poste obligatoire.
 */
@Entity
@Table(name = "recruitment_requests", indexes = {
    @Index(name = "idx_rr_status", columnList = "status"),
    @Index(name = "idx_rr_department", columnList = "department"),
    @Index(name = "idx_rr_deadline", columnList = "deadline")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RecruitmentRequest extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by_user_id", nullable = false)
    private User requestedBy;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "job_description_id", nullable = false)
    private JobDescription jobDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private RequestStatus status = RequestStatus.PENDING;

    @Column(nullable = false)
    private LocalDate deadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    @Column(nullable = false)
    private String department;

    @Column(nullable = false)
    @Builder.Default
    private boolean published = false;

    @OneToMany(mappedBy = "recruitmentRequest", cascade = CascadeType.ALL)
    @Builder.Default
    private List<CurriculumVitae> cvList = new ArrayList<>();
}
