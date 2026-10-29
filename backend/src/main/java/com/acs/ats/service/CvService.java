package com.acs.ats.service;

import com.acs.ats.dto.request.CvSelectionRequest;
import com.acs.ats.dto.response.CvResponse;
import com.acs.ats.entity.Candidate;
import com.acs.ats.entity.CurriculumVitae;
import com.acs.ats.entity.RecruitmentRequest;
import com.acs.ats.entity.User;
import com.acs.ats.enums.*;
import com.acs.ats.event.CvUploadedEvent;
import com.acs.ats.exception.BadRequestException;
import com.acs.ats.exception.ResourceNotFoundException;
import com.acs.ats.repository.CandidateRepository;
import com.acs.ats.repository.CvRepository;
import com.acs.ats.repository.RecruitmentRequestRepository;
import com.acs.ats.repository.UserRepository;
import com.acs.ats.storage.CvStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

/**
 * Service de gestion des CV (EF-1.1 à EF-1.7, EF-3.1 à EF-3.4).
 *
 * Responsabilités :
 * - Ingestion et rangement dans le service de stockage (EF-3.1)
 * - Déclenchement du parsing IA (EF-3.3)
 * - Classification par spécialité/séniorité (EF-1.2, EF-1.3)
 * - Signalement des écarts (EF-1.6) — aide à la décision, pas de rejet auto
 * - Décision humaine tracée (EF-1.7) — RGPD art. 22
 * - Recherche multicritère (EF-1.4)
 *
 * Le service ne connaît plus le disque : le stockage physique est délégué à
 * {@code CvStorageService}, ce qui permet le remplacement futur du disque
 * local par un stockage objet sans toucher à la logique métier.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CvService {

    private final CvRepository cvRepo;
    private final CandidateRepository candidateRepo;
    private final RecruitmentRequestRepository requestRepo;
    private final UserRepository userRepo;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher eventPublisher;
    private final CvStorageService cvStorage;

    // ==================== UPLOAD DEPUIS L'INTERFACE (EF-3.1, EF-3.2) ====================

    @Transactional
    public CvResponse upload(MultipartFile file, String department, Long recruitmentRequestId,
                             String candidateEmail, String candidateFirstName,
                             String candidateLastName, String candidatePhone) {

        Candidate candidate = findOrCreateCandidate(candidateEmail, candidateFirstName,
                candidateLastName, candidatePhone);

        // Le service de stockage produit une clé opaque à partir de l'identité
        // du candidat. C'est cette clé — et rien d'autre — qui est persistée.
        String storageKey = cvStorage.store(file, candidate.getFirstName(), candidate.getLastName());

        return persistAndPublish(candidate, file.getOriginalFilename(), storageKey,
                department, recruitmentRequestId, CvSource.WEB_FORM);
    }
    @Transactional
    public CvResponse upload(MultipartFile file, String department, Long recruitmentRequestId,
                             String candidateEmail, String candidateFirstName,
                             String candidateLastName, String candidatePhone, CvSource source) {

        Candidate candidate = findOrCreateCandidate(candidateEmail, candidateFirstName,
                candidateLastName, candidatePhone);

        String storageKey = cvStorage.store(file, candidate.getFirstName(), candidate.getLastName());

        return persistAndPublish(candidate, file.getOriginalFilename(), storageKey,
                department, recruitmentRequestId, source);
    }

    // ==================== INGESTION DEPUIS UN CANAL EXTERNE (email, portail) ====================

    /**
     * Point d'entrée pour les canaux non-HTTP.
     * Utilisé par le connecteur email, à l'avenir par le portail candidat.
     * Suit exactement le même parcours que {@link #upload} : stockage,
     * persistance, publication d'événement — donc parsing, classification,
     * notification par le même pipeline (EF-3.1 : point d'entrée unique).
     */
    @Transactional
    public CvResponse ingest(byte[] bytes, String originalFileName, String department,
                             Long recruitmentRequestId,
                             String candidateEmail, String candidateFirstName,
                             String candidateLastName, String candidatePhone,
                             CvSource source) {

        Candidate candidate = findOrCreateCandidate(candidateEmail, candidateFirstName,
                candidateLastName, candidatePhone);

        String storageKey = cvStorage.store(bytes, originalFileName,
                candidate.getFirstName(), candidate.getLastName());

        return persistAndPublish(candidate, originalFileName, storageKey,
                department, recruitmentRequestId, source);
    }

    private CvResponse persistAndPublish(Candidate candidate, String originalFileName,
                                         String storageKey, String department,
                                         Long recruitmentRequestId, CvSource source) {

        CurriculumVitae cv = CurriculumVitae.builder()
                .candidate(candidate)
                .originalFileName(originalFileName)
                .storageKey(storageKey)
                // La colonne stored_file_path est encore NOT NULL (héritage V1,
                // non levée par la V3 pour rester rétrocompatible). On y écrit
                // la même valeur que storageKey — c'est acceptable puisque la
                // lecture privilégie systématiquement storageKey.
                .storedFilePath(storageKey)
                .receptionDate(LocalDateTime.now())
                .department(department)
                .source(source)
                .build();

        if (recruitmentRequestId != null) {
            RecruitmentRequest rr = requestRepo.findById(recruitmentRequestId)
                    .orElseThrow(() -> new ResourceNotFoundException("RecruitmentRequest", recruitmentRequestId));
            cv.setRecruitmentRequest(rr);
        }

        cv = cvRepo.save(cv);
        log.info("CV ingéré : id={}, source={}, clé={}", cv.getId(), source, storageKey);

        // Le parsing démarrera après validation de cette transaction — voir
        // CvUploadedEventListener. Publier avant le commit garantirait une
        // race condition (le thread de parsing chercherait un CV pas encore
        // visible en base).
        eventPublisher.publishEvent(new CvUploadedEvent(cv.getId()));

        return toResponse(cv);
    }

    // ==================== RECHERCHE MULTICRITÈRE (EF-1.4) ====================

    public Page<CvResponse> search(SelectionStatus selectionStatus,
                                   CvProcessingStatus processingStatus,
                                   String department,
                                   LocalDateTime from, LocalDateTime to,
                                   Specialty specialty,
                                   Pageable pageable) {
        return cvRepo.search(selectionStatus, processingStatus, department, from, to, specialty, pageable)
                .map(this::toResponse);
    }

    public CvResponse findById(Long id) {
        return toResponse(cvRepo.findByIdWithCandidate(id)
                .orElseThrow(() -> new ResourceNotFoundException("CurriculumVitae", id)));
    }

    // ==================== SIGNALEMENT ÉCARTS (EF-1.6) ====================

    /**
     * Compare un CV aux critères objectifs de la fiche de poste.
     * Signale les écarts (spécialité, séniorité, expérience min)
     * SANS écarter le CV — c'est une aide à la décision.
     */
    @Transactional
    public CvResponse flagIfMismatch(Long cvId, Long recruitmentRequestId) {
        CurriculumVitae cv = getOrThrow(cvId);
        RecruitmentRequest rr = requestRepo.findById(recruitmentRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("RecruitmentRequest", recruitmentRequestId));

        Candidate candidate = cv.getCandidate();
        var jd = rr.getJobDescription();
        StringBuilder motives = new StringBuilder();

        if (candidate.getSpecialty() != null && candidate.getSpecialty() != jd.getSpecialty()) {
            motives.append("Specialty mismatch: candidate=")
                    .append(candidate.getSpecialty()).append(", required=")
                    .append(jd.getSpecialty()).append(". ");
        }
        if (candidate.getSeniorityLevel() != null && candidate.getSeniorityLevel() != jd.getSeniorityLevel()) {
            motives.append("Seniority mismatch: candidate=")
                    .append(candidate.getSeniorityLevel()).append(", required=")
                    .append(jd.getSeniorityLevel()).append(". ");
        }
        if (candidate.getYearsOfExperience() != null
                && candidate.getYearsOfExperience() < jd.getMinYearsExperience()) {
            motives.append("Experience below minimum: candidate=")
                    .append(candidate.getYearsOfExperience()).append("yrs, required=")
                    .append(jd.getMinYearsExperience()).append("yrs. ");
        }

        if (!motives.isEmpty()) {
            cv.setSelectionStatus(SelectionStatus.FLAGGED);
            cv.setSelectionMotive(motives.toString().trim());
            cv = cvRepo.save(cv);
            log.info("CV {} flagged: {}", cvId, motives);
        }

        return toResponse(cv);
    }

    // ==================== DÉCISION HUMAINE (EF-1.7) ====================

    /**
     * Le chargé de recrutement statue sur un CV.
     * - Décision réversible (peut repasser de REJECTED à SHORTLISTED/RETAINED)
     * - Tracée avec auteur + horodatage + motif
     * - Aucun écartement automatique (RGPD art. 22)
     */
    @Transactional
    public CvResponse decide(Long cvId, CvSelectionRequest req, String userEmail) {
        CurriculumVitae cv = getOrThrow(cvId);
        User decidedBy = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Motif obligatoire pour REJECTED
        if (req.getStatus() == SelectionStatus.REJECTED
                && (req.getMotive() == null || req.getMotive().isBlank())) {
            throw new BadRequestException("A motive is required when rejecting a CV (RGPD traceability)");
        }

        // On ne peut pas mettre PENDING ou FLAGGED manuellement
        if (req.getStatus() == SelectionStatus.PENDING || req.getStatus() == SelectionStatus.FLAGGED) {
            throw new BadRequestException("Manual status can only be SHORTLISTED, REJECTED or RETAINED");
        }

        cv.setSelectionStatus(req.getStatus());
        cv.setSelectionMotive(req.getMotive());
        cv.setSelectionDecidedBy(decidedBy);
        cv.setSelectionDecidedAt(LocalDateTime.now());

        cv = cvRepo.save(cv);
        log.info("CV {} decision: {} by {}", cvId, req.getStatus(), userEmail);

        return toResponse(cv);
    }

    // ==================== CLASSIFICATION (EF-1.2, EF-1.3) ====================

    /**
     * Classifie la séniorité par règle depuis les années d'expérience.
     * Appelé après le parsing IA.
     */
    public SeniorityLevel classifySeniority(int yearsOfExperience) {
        if (yearsOfExperience < 1) return SeniorityLevel.JUNIOR;
        if (yearsOfExperience < 3) return SeniorityLevel.CONFIRMED;
        if (yearsOfExperience < 7) return SeniorityLevel.SENIOR;
        return SeniorityLevel.EXPERT;
    }

    // ==================== TÉLÉCHARGEMENT ====================

    /** Charge le fichier physique via le service de stockage. */
    public Resource loadCvFile(Long cvId) {
        CurriculumVitae cv = getOrThrow(cvId);
        String key = cv.getStorageKey() != null ? cv.getStorageKey() : cv.getStoredFilePath();
        if (key == null) {
            throw new ResourceNotFoundException("Aucun fichier associé au CV " + cvId);
        }
        return cvStorage.retrieve(key);
    }

    // ==================== Private helpers ====================

    private CurriculumVitae getOrThrow(Long id) {
        return cvRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CurriculumVitae", id));
    }

    private Candidate findOrCreateCandidate(String email, String firstName,
                                            String lastName, String phone) {
        if (email != null) {
            return candidateRepo.findByEmail(email).orElseGet(() -> {
                Candidate c = Candidate.builder()
                        .email(email)
                        .firstName(firstName)
                        .lastName(lastName)
                        .phone(phone)
                        .build();
                return candidateRepo.save(c);
            });
        }
        // No email — create new candidate
        Candidate c = Candidate.builder()
                .firstName(firstName)
                .lastName(lastName)
                .phone(phone)
                .build();
        return candidateRepo.save(c);
    }

    /** Visibilité publique volontaire : réutilisé par CvSemanticSearchService (V2) pour garantir un mapping identique. */
    public CvResponse toResponse(CurriculumVitae cv) {
        CvResponse r = new CvResponse();
        r.setId(cv.getId());
        r.setOriginalFileName(cv.getOriginalFileName());
        r.setReceptionDate(cv.getReceptionDate());
        r.setProcessingStatus(cv.getProcessingStatus());
        r.setSelectionStatus(cv.getSelectionStatus());
        r.setSelectionMotive(cv.getSelectionMotive());
        r.setDepartment(cv.getDepartment());
        r.setCreatedAt(cv.getCreatedAt());
        r.setSource(cv.getSource() != null ? cv.getSource().name() : null);

        if (cv.getRecruitmentRequest() != null) {
            r.setRecruitmentRequestId(cv.getRecruitmentRequest().getId());
            if (cv.getRecruitmentRequest().getJobDescription() != null) {
                r.setRecruitmentRequestTitle(cv.getRecruitmentRequest().getJobDescription().getTitle());
            }
        }

        Candidate c = cv.getCandidate();
        if (c != null) {
            r.setCandidateId(c.getId());
            r.setCandidateName(c.getFirstName() + " " + c.getLastName());
            r.setCandidateEmail(c.getEmail());
            r.setCandidateSpecialty(c.getSpecialty());
            r.setCandidateSeniority(c.getSeniorityLevel());
            r.setYearsOfExperience(c.getYearsOfExperience());
            r.setSkills(c.getSkills());
        }
        return r;
    }
}
