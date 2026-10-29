package com.acs.ats.service;

import com.acs.ats.dto.request.CvSelectionRequest;
import com.acs.ats.entity.Candidate;
import com.acs.ats.entity.CurriculumVitae;
import com.acs.ats.entity.JobDescription;
import com.acs.ats.entity.RecruitmentRequest;
import com.acs.ats.entity.User;
import com.acs.ats.enums.*;
import com.acs.ats.exception.BadRequestException;
import com.acs.ats.repository.CandidateRepository;
import com.acs.ats.repository.CvRepository;
import com.acs.ats.repository.RecruitmentRequestRepository;
import com.acs.ats.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests des règles de décision sur un CV (EF-1.6, EF-1.7).
 *
 * Ces règles portent la conformité RGPD du système : aucun écartement
 * automatique, motif obligatoire, traçabilité de l'auteur et de la date,
 * réversibilité de la décision.
 */
@ExtendWith(MockitoExtension.class)
class CvServiceDecisionTest {

    @Mock private CvRepository cvRepo;
    @Mock private CandidateRepository candidateRepo;
    @Mock private RecruitmentRequestRepository requestRepo;
    @Mock private UserRepository userRepo;
    @Mock private NotificationService notificationService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private com.acs.ats.storage.CvStorageService cvStorage;

    @InjectMocks private CvService cvService;

    private static final String RECRUITER_EMAIL = "rh@acs.ma";

    private User recruiter() {
        User u = new User();
        u.setId(1L);
        u.setEmail(RECRUITER_EMAIL);
        u.setFirstName("Fatima");
        u.setLastName("El Amrani");
        u.setRole(Role.RH);
        return u;
    }

    private CurriculumVitae pendingCv() {
        CurriculumVitae cv = new CurriculumVitae();
        cv.setId(10L);
        cv.setSelectionStatus(SelectionStatus.PENDING);
        cv.setCandidate(new Candidate());
        return cv;
    }

    private void givenCvAndRecruiter(CurriculumVitae cv) {
        when(cvRepo.findById(cv.getId())).thenReturn(Optional.of(cv));
        when(userRepo.findByEmail(RECRUITER_EMAIL)).thenReturn(Optional.of(recruiter()));
        when(cvRepo.save(any(CurriculumVitae.class))).thenAnswer(i -> i.getArgument(0));
    }

    private CvSelectionRequest decision(SelectionStatus status, String motive) {
        CvSelectionRequest req = new CvSelectionRequest();
        req.setStatus(status);
        req.setMotive(motive);
        return req;
    }

    // ---------- Motif obligatoire au rejet ----------

    @Test
    @DisplayName("Un rejet sans motif est refusé — traçabilité RGPD")
    void rejectsRejectionWithoutMotive() {
        CurriculumVitae cv = pendingCv();
        when(cvRepo.findById(10L)).thenReturn(Optional.of(cv));
        when(userRepo.findByEmail(RECRUITER_EMAIL)).thenReturn(Optional.of(recruiter()));

        assertThatThrownBy(() ->
                cvService.decide(10L, decision(SelectionStatus.REJECTED, null), RECRUITER_EMAIL))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("motive");

        verify(cvRepo, never()).save(any());
    }

    @Test
    @DisplayName("Un rejet dont le motif est vide est refusé")
    void rejectsRejectionWithBlankMotive() {
        CurriculumVitae cv = pendingCv();
        when(cvRepo.findById(10L)).thenReturn(Optional.of(cv));
        when(userRepo.findByEmail(RECRUITER_EMAIL)).thenReturn(Optional.of(recruiter()));

        assertThatThrownBy(() ->
                cvService.decide(10L, decision(SelectionStatus.REJECTED, "   "), RECRUITER_EMAIL))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Un rejet motivé est accepté et enregistre le motif")
    void acceptsMotivatedRejection() {
        CurriculumVitae cv = pendingCv();
        givenCvAndRecruiter(cv);

        var result = cvService.decide(10L,
                decision(SelectionStatus.REJECTED, "Spécialité hors périmètre du poste"),
                RECRUITER_EMAIL);

        assertThat(result.getSelectionStatus()).isEqualTo(SelectionStatus.REJECTED);
        assertThat(result.getSelectionMotive()).isEqualTo("Spécialité hors périmètre du poste");
    }

    // ---------- Traçabilité ----------

    @Test
    @DisplayName("La décision enregistre son auteur et son horodatage")
    void recordsDecisionAuthorAndTimestamp() {
        CurriculumVitae cv = pendingCv();
        givenCvAndRecruiter(cv);

        cvService.decide(10L, decision(SelectionStatus.RETAINED, null), RECRUITER_EMAIL);

        assertThat(cv.getSelectionDecidedBy()).isNotNull();
        assertThat(cv.getSelectionDecidedBy().getEmail()).isEqualTo(RECRUITER_EMAIL);
        assertThat(cv.getSelectionDecidedAt()).isNotNull();
    }

    // ---------- Statuts interdits en saisie manuelle ----------

    @Test
    @DisplayName("Le statut PENDING ne peut pas être posé manuellement")
    void forbidsManualPendingStatus() {
        CurriculumVitae cv = pendingCv();
        when(cvRepo.findById(10L)).thenReturn(Optional.of(cv));
        when(userRepo.findByEmail(RECRUITER_EMAIL)).thenReturn(Optional.of(recruiter()));

        assertThatThrownBy(() ->
                cvService.decide(10L, decision(SelectionStatus.PENDING, null), RECRUITER_EMAIL))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Le statut FLAGGED ne peut pas être posé manuellement")
    void forbidsManualFlaggedStatus() {
        CurriculumVitae cv = pendingCv();
        when(cvRepo.findById(10L)).thenReturn(Optional.of(cv));
        when(userRepo.findByEmail(RECRUITER_EMAIL)).thenReturn(Optional.of(recruiter()));

        assertThatThrownBy(() ->
                cvService.decide(10L, decision(SelectionStatus.FLAGGED, null), RECRUITER_EMAIL))
                .isInstanceOf(BadRequestException.class);
    }

    // ---------- Réversibilité (RGPD art. 22) ----------

    @Test
    @DisplayName("Un CV rejeté peut être repris — la décision est réversible")
    void allowsReversingARejection() {
        CurriculumVitae cv = pendingCv();
        cv.setSelectionStatus(SelectionStatus.REJECTED);
        cv.setSelectionMotive("Erreur d'appréciation");
        givenCvAndRecruiter(cv);

        var result = cvService.decide(10L,
                decision(SelectionStatus.SHORTLISTED, null), RECRUITER_EMAIL);

        assertThat(result.getSelectionStatus()).isEqualTo(SelectionStatus.SHORTLISTED);
    }

    // ---------- Signalement automatique (EF-1.6) ----------

    private RecruitmentRequest requestRequiring(Specialty specialty,
                                                SeniorityLevel seniority,
                                                int minYears) {
        JobDescription jd = new JobDescription();
        jd.setSpecialty(specialty);
        jd.setSeniorityLevel(seniority);
        jd.setMinYearsExperience(minYears);

        RecruitmentRequest rr = new RecruitmentRequest();
        rr.setId(99L);
        rr.setJobDescription(jd);
        return rr;
    }

    private CurriculumVitae cvOfCandidate(Specialty specialty, SeniorityLevel seniority, Integer years) {
        Candidate c = new Candidate();
        c.setSpecialty(specialty);
        c.setSeniorityLevel(seniority);
        c.setYearsOfExperience(years);

        CurriculumVitae cv = new CurriculumVitae();
        cv.setId(10L);
        cv.setSelectionStatus(SelectionStatus.PENDING);
        cv.setCandidate(c);
        return cv;
    }

    @Test
    @DisplayName("Un candidat conforme n'est pas signalé")
    void doesNotFlagMatchingCandidate() {
        CurriculumVitae cv = cvOfCandidate(Specialty.CLOUD, SeniorityLevel.SENIOR, 5);
        when(cvRepo.findById(10L)).thenReturn(Optional.of(cv));
        when(requestRepo.findById(99L)).thenReturn(Optional.of(
                requestRequiring(Specialty.CLOUD, SeniorityLevel.SENIOR, 3)));

        var result = cvService.flagIfMismatch(10L, 99L);

        assertThat(result.getSelectionStatus()).isEqualTo(SelectionStatus.PENDING);
        verify(cvRepo, never()).save(any());
    }

    @Test
    @DisplayName("Une expérience inférieure au minimum est signalée, pas rejetée")
    void flagsInsufficientExperienceWithoutRejecting() {
        CurriculumVitae cv = cvOfCandidate(Specialty.CLOUD, SeniorityLevel.SENIOR, 1);
        when(cvRepo.findById(10L)).thenReturn(Optional.of(cv));
        when(requestRepo.findById(99L)).thenReturn(Optional.of(
                requestRequiring(Specialty.CLOUD, SeniorityLevel.SENIOR, 5)));
        when(cvRepo.save(any(CurriculumVitae.class))).thenAnswer(i -> i.getArgument(0));

        var result = cvService.flagIfMismatch(10L, 99L);

        // Le système signale — il n'écarte jamais de lui-même (RGPD art. 22).
        assertThat(result.getSelectionStatus()).isEqualTo(SelectionStatus.FLAGGED);
        assertThat(result.getSelectionStatus()).isNotEqualTo(SelectionStatus.REJECTED);
        assertThat(result.getSelectionMotive()).contains("Experience below minimum");
    }

    @Test
    @DisplayName("Un écart de spécialité est signalé avec son motif")
    void flagsSpecialtyMismatch() {
        CurriculumVitae cv = cvOfCandidate(Specialty.HR, SeniorityLevel.SENIOR, 5);
        when(cvRepo.findById(10L)).thenReturn(Optional.of(cv));
        when(requestRepo.findById(99L)).thenReturn(Optional.of(
                requestRequiring(Specialty.CLOUD, SeniorityLevel.SENIOR, 3)));
        when(cvRepo.save(any(CurriculumVitae.class))).thenAnswer(i -> i.getArgument(0));

        var result = cvService.flagIfMismatch(10L, 99L);

        assertThat(result.getSelectionStatus()).isEqualTo(SelectionStatus.FLAGGED);
        assertThat(result.getSelectionMotive()).contains("Specialty mismatch");
    }

    @Test
    @DisplayName("Plusieurs écarts sont cumulés dans le motif")
    void accumulatesMultipleMismatchMotives() {
        CurriculumVitae cv = cvOfCandidate(Specialty.HR, SeniorityLevel.JUNIOR, 1);
        when(cvRepo.findById(10L)).thenReturn(Optional.of(cv));
        when(requestRepo.findById(99L)).thenReturn(Optional.of(
                requestRequiring(Specialty.CLOUD, SeniorityLevel.EXPERT, 8)));
        when(cvRepo.save(any(CurriculumVitae.class))).thenAnswer(i -> i.getArgument(0));

        var result = cvService.flagIfMismatch(10L, 99L);

        assertThat(result.getSelectionMotive())
                .contains("Specialty mismatch")
                .contains("Seniority mismatch")
                .contains("Experience below minimum");
    }

    @Test
    @DisplayName("Un candidat non encore analysé n'est pas signalé à tort")
    void doesNotFlagUnparsedCandidate() {
        CurriculumVitae cv = cvOfCandidate(null, null, null);
        when(cvRepo.findById(10L)).thenReturn(Optional.of(cv));
        when(requestRepo.findById(99L)).thenReturn(Optional.of(
                requestRequiring(Specialty.CLOUD, SeniorityLevel.SENIOR, 3)));

        var result = cvService.flagIfMismatch(10L, 99L);

        assertThat(result.getSelectionStatus()).isEqualTo(SelectionStatus.PENDING);
    }

    // ---------- Classification de séniorité (EF-1.3) ----------

    @Test
    @DisplayName("Les paliers de séniorité respectent les seuils définis")
    void classifiesSeniorityByThresholds() {
        assertThat(cvService.classifySeniority(0)).isEqualTo(SeniorityLevel.JUNIOR);
        assertThat(cvService.classifySeniority(1)).isEqualTo(SeniorityLevel.CONFIRMED);
        assertThat(cvService.classifySeniority(2)).isEqualTo(SeniorityLevel.CONFIRMED);
        assertThat(cvService.classifySeniority(3)).isEqualTo(SeniorityLevel.SENIOR);
        assertThat(cvService.classifySeniority(6)).isEqualTo(SeniorityLevel.SENIOR);
        assertThat(cvService.classifySeniority(7)).isEqualTo(SeniorityLevel.EXPERT);
        assertThat(cvService.classifySeniority(20)).isEqualTo(SeniorityLevel.EXPERT);
    }
}
