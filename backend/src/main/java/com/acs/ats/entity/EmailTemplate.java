package com.acs.ats.entity;

import com.acs.ats.enums.EmailTemplateType;
import jakarta.persistence.*;
import lombok.*;

/**
 * Modèle de courriel paramétrable (EF-4.8, EF-4.9).
 * Les modèles de refus restent neutres — pas de motif interne exposé.
 */
@Entity
@Table(name = "email_templates")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EmailTemplate extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true)
    private EmailTemplateType type;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    /** Champ de personnalisation facultatif (EF-4.9). */
    @Column(name = "personalization_field", columnDefinition = "TEXT")
    private String personalizationField;

    @Builder.Default
    @Column(nullable = false)
    private boolean active = true;
}
