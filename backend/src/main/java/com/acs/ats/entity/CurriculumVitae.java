package com.acs.ats.entity;

import com.acs.ats.enums.CvProcessingStatus;
import com.acs.ats.enums.CvSource;
import com.acs.ats.enums.SelectionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Document de candidature (SRS §6.2).
 *
 * Trois niveaux de stockage :
 * 1. Fichier source (UUID dans /uploads/cv/)
 * 2. Données structurées en base (extractedData)
 * 3. Représentation vectorielle (hors scope V1 monolithe)
 *
 * Le statut de sélection (EF-1.6, EF-1.7) est toujours décidé par un humain.
 * Le signalement automatique (FLAGGED) est une aide à la décision, jamais un rejet.
 */
@Entity
@Table(name = "curriculum_vitae", indexes = {
    @Index(name = "idx_cv_status", columnList = "processing_status"),
    @Index(name = "idx_cv_selection", columnList = "selection_status"),
    @Index(name = "idx_cv_reception", columnList = "reception_date"),
    @Index(name = "idx_cv_department", columnList = "department")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CurriculumVitae extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id")
    private Candidate candidate;

    @Column(name = "original_file_name", nullable = false)
    private String originalFileName;

    /**
     * Chemin absolu historique du fichier stocké. Conservé pour compatibilité
     * avec les enregistrements antérieurs à la V3. Ne pas utiliser pour les
     * nouveaux CV : le service {@code CvStorageService} n'expose plus de
     * chemin, seulement une clé opaque.
     */
    @Column(name = "stored_file_path", unique = true)
    private String storedFilePath;

    /**
     * Clé opaque du fichier dans le service de stockage. Indépendante du
     * support sous-jacent (disque local, futur stockage objet). Le
     * {@code CvStorageService} la résout à la lecture.
     */
    @Column(name = "storage_key", unique = true)
    private String storageKey;

    /** Canal par lequel le CV est entré dans la plateforme (EF-1.5). */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private CvSource source = CvSource.WEB_FORM;

    @Column(name = "reception_date", nullable = false)
    private LocalDateTime receptionDate;

    /** Statut technique du traitement IA. */
    @Enumerated(EnumType.STRING)
    @Column(name = "processing_status", nullable = false)
    @Builder.Default
    private CvProcessingStatus processingStatus = CvProcessingStatus.RECEIVED;

    /** Statut de sélection RH — toujours décidé par un humain (RGPD art. 22). */
    @Enumerated(EnumType.STRING)
    @Column(name = "selection_status", nullable = false)
    @Builder.Default
    private SelectionStatus selectionStatus = SelectionStatus.PENDING;

    /** Motif du signalement ou de l'écartement. */
    @Column(name = "selection_motive", columnDefinition = "TEXT")
    private String selectionMotive;

    /** Chargé de recrutement ayant pris la décision. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by_user_id")
    private User selectionDecidedBy;

    @Column(name = "selection_decided_at")
    private LocalDateTime selectionDecidedAt;

    /** Données extraites par le service IA (JSON). */
    @Column(name = "extracted_data", columnDefinition = "TEXT")
    private String extractedData;

    /**
     * Texte brut extrait du fichier (PDFBox/POI), conservé pour la recherche
     * par similarité TF-IDF (V2). Nullable — absent tant que le parsing n'a
     * pas abouti, ou pour les CV créés avant cette migration.
     */
    @Column(name = "raw_text", columnDefinition = "TEXT")
    private String rawText;

    /** Département concerné par cette candidature. */
    private String department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recruitment_request_id")
    private RecruitmentRequest recruitmentRequest;

    /** Nombre de tentatives d'appel au service IA (pour retraitement EF-3.4). */
    @Column(name = "retry_count")
    @Builder.Default
    private int retryCount = 0;
}
