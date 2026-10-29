package com.acs.ats.entity;

import com.acs.ats.enums.ContractType;
import com.acs.ats.enums.SeniorityLevel;
import com.acs.ats.enums.Specialty;
import jakarta.persistence.*;
import lombok.*;

/**
 * Fiche de poste normalisée (EF-2.2).
 * Champs obligatoires issus du cahier des charges §3.2 et du modèle §5.
 */
@Entity
@Table(name = "job_descriptions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class JobDescription extends BaseEntity {

    @Column(nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "contract_type", nullable = false)
    private ContractType contractType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Specialty specialty;

    @Enumerated(EnumType.STRING)
    @Column(name = "seniority_level", nullable = false)
    private SeniorityLevel seniorityLevel;

    @Column(name = "min_years_experience", nullable = false)
    private Integer minYearsExperience;

    /** Compétences techniques, séparées par virgules. */
    @Column(name = "technical_skills", columnDefinition = "TEXT")
    private String technicalSkills;

    /** Compétences transversales, séparées par virgules. */
    @Column(name = "soft_skills", columnDefinition = "TEXT")
    private String softSkills;

    @Column(name = "number_of_positions", nullable = false)
    private Integer numberOfPositions;

    @Column(columnDefinition = "TEXT")
    private String description;
}
