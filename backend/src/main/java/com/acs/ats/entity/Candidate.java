package com.acs.ats.entity;

import com.acs.ats.enums.SeniorityLevel;
import com.acs.ats.enums.Specialty;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Postulant (SRS §6.2).
 * Spécialité et séniorité sont déduites automatiquement par le service IA
 * puis classées par règle (EF-1.2, EF-1.3).
 */
@Entity
@Table(name = "candidates", indexes = {
    @Index(name = "idx_candidate_email", columnList = "email"),
    @Index(name = "idx_candidate_specialty", columnList = "specialty"),
    @Index(name = "idx_candidate_seniority", columnList = "seniority_level")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Candidate extends BaseEntity {

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(unique = true)
    private String email;

    private String phone;

    @Enumerated(EnumType.STRING)
    private Specialty specialty;

    @Enumerated(EnumType.STRING)
    @Column(name = "seniority_level")
    private SeniorityLevel seniorityLevel;

    @Column(name = "years_of_experience")
    private Integer yearsOfExperience;

    /** Compétences extraites, stockées en texte séparé par virgules. */
    @Column(columnDefinition = "TEXT")
    private String skills;

    @OneToMany(mappedBy = "candidate", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<CurriculumVitae> cvList = new ArrayList<>();
}
