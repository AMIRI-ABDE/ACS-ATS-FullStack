package com.acs.ats.service;

import com.acs.ats.entity.Candidate;
import com.acs.ats.entity.CurriculumVitae;
import com.acs.ats.enums.CvProcessingStatus;
import com.acs.ats.enums.NotificationType;
import com.acs.ats.enums.Role;
import com.acs.ats.enums.SeniorityLevel;
import com.acs.ats.repository.CandidateRepository;
import com.acs.ats.repository.CvRepository;
import com.acs.ats.storage.CvStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Orchestration du parsing interne des CV (EF-3.3, EF-3.4).
 *
 * Choix retenu pour la V1 (contrainte de calendrier) : le parsing est réalisé
 * en interne (voir {@link CvTextExtractor} et {@link CvClassifier}) plutôt
 * que par un service IA externe. Pour rester fidèle au comportement attendu
 * par le SRS §2.5/§3.3 et au récit US-11, le traitement demeure asynchrone et
 * simule une latence variable : au-delà du délai configuré
 * (ats.cv-parsing.timeout-ms), le CV est placé en file d'attente
 * (QUEUED_FOR_RETRY) et automatiquement retraité par {@link CvRetryScheduler},
 * jusqu'à épuisement du nombre maximal de tentatives (ERROR).
 *
 * Aucune méthode de cette classe n'est appelée en interne par une autre
 * méthode de la même classe : l'entrée asynchrone (parseAsync) est toujours
 * invoquée depuis un autre bean (CvService, CvRetryScheduler) afin que le
 * proxy Spring @Async s'applique correctement.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CvParsingService {

    private final CvRepository cvRepository;
    private final CandidateRepository candidateRepository;
    private final CvTextExtractor textExtractor;
    private final CvClassifier classifier;
    private final NotificationService notificationService;
    private final CvStorageService cvStorage;

    /**
     * Active la simulation de latence variable. Désactivée par défaut : le
     * parsing s'exécute alors à sa vitesse réelle, sans échec artificiel.
     *
     * Activer uniquement pour démontrer le mécanisme de mise en file d'attente
     * et de retraitement (EF-3.4, US-11). Laissée active, elle fait échouer une
     * fraction des traitements de façon purement aléatoire, ce qui est un
     * comportement indésirable en démonstration comme en exploitation.
     */
    @Value("${ats.cv-parsing.simulate-latency}")
    private boolean simulateLatency;

    @Value("${ats.cv-parsing.min-delay-ms}")
    private long minDelayMs;
    @Value("${ats.cv-parsing.max-delay-ms}")
    private long maxDelayMs;
    @Value("${ats.cv-parsing.timeout-ms}")
    private long timeoutMs;
    @Value("${ats.cv-parsing.max-retries}")
    private int maxRetries;

    /**
     * Point d'entrée asynchrone. Appelé après upload (CvService) ou par le
     * planificateur de retraitement (CvRetryScheduler).
     */
    @Async("cvParsingExecutor")
    public void parseAsync(Long cvId) {
        CurriculumVitae cv = cvRepository.findByIdWithCandidate(cvId).orElse(null);
        if (cv == null) {
            log.warn("Parsing annulé : CV {} introuvable", cvId);
            return;
        }

        cv.setProcessingStatus(CvProcessingStatus.PROCESSING);
        cvRepository.save(cv);
        log.info("CV {} : parsing démarré", cvId);

        if (simulateLatency) {
            long simulatedDelay = ThreadLocalRandom.current().nextLong(minDelayMs, maxDelayMs + 1);
            boolean willTimeout = simulatedDelay > timeoutMs;

            // On n'attend jamais au-delà du délai d'expiration : un traitement
            // qui dépasse le seuil est abandonné AU seuil, pas à la fin de sa
            // durée théorique. Attendre la durée complète immobiliserait un
            // thread du pool sans bénéfice — c'est précisément ce qu'un délai
            // d'expiration est censé empêcher.
            sleep(willTimeout ? timeoutMs : simulatedDelay);

            if (willTimeout) {
                handleTimeout(cv);
                return;
            }
        }

        try {
            processExtraction(cv);
        } catch (Exception e) {
            log.error("Échec du parsing pour le CV {}", cv.getId(), e);
            cv.setProcessingStatus(CvProcessingStatus.ERROR);
            cvRepository.save(cv);
        }
    }

    private void processExtraction(CurriculumVitae cv) {
        // Passer par le service de stockage : le parsing ignore où et comment
        // le fichier est rangé (disque local aujourd'hui, stockage objet demain).
        String key = cv.getStorageKey() != null ? cv.getStorageKey() : cv.getStoredFilePath();
        String rawText;
        try (var in = cvStorage.retrieve(key).getInputStream()) {
            rawText = textExtractor.extractText(in, cv.getOriginalFileName());
        } catch (java.io.IOException e) {
            throw new RuntimeException("Échec de la lecture du fichier CV " + cv.getId(), e);
        }
        CvClassifier.ClassificationResult result = classifier.classify(rawText);

        Candidate candidate = cv.getCandidate();
        if (candidate != null) {
            if (candidate.getSpecialty() == null) {
                candidate.setSpecialty(result.specialty());
            }
            if (candidate.getYearsOfExperience() == null && result.yearsOfExperience() != null) {
                candidate.setYearsOfExperience(result.yearsOfExperience());
            }
            candidate.setSeniorityLevel(classifySeniority(candidate.getYearsOfExperience()));
            if (candidate.getSkills() == null || candidate.getSkills().isBlank()) {
                candidate.setSkills(String.join(", ", result.skills()));
            }
            candidateRepository.save(candidate);
        }

        cv.setExtractedData(result.toJson());
        cv.setRawText(rawText);
        cv.setProcessingStatus(CvProcessingStatus.PROCESSED);
        cvRepository.save(cv);

        notifyRh(cv);
        log.info("CV {} traité : spécialité={}, séniorité={}, expérience={}",
                cv.getId(), result.specialty(),
                candidate != null ? candidate.getSeniorityLevel() : null,
                result.yearsOfExperience());
    }

    private void handleTimeout(CurriculumVitae cv) {
        int attempts = cv.getRetryCount() + 1;
        cv.setRetryCount(attempts);
        if (attempts >= maxRetries) {
            cv.setProcessingStatus(CvProcessingStatus.ERROR);
            log.warn("CV {} : échec définitif après {} tentatives (délai simulé dépassé)",
                    cv.getId(), attempts);
        } else {
            cv.setProcessingStatus(CvProcessingStatus.QUEUED_FOR_RETRY);
            log.info("CV {} : délai simulé dépassé, mis en file d'attente (tentative {}/{})",
                    cv.getId(), attempts, maxRetries);
        }
        cvRepository.save(cv);
    }

    private void notifyRh(CurriculumVitae cv) {
        String name = cv.getCandidate() != null
                ? (cv.getCandidate().getFirstName() + " " + cv.getCandidate().getLastName())
                : "un candidat";
        notificationService.notifyByRole(Role.RH, NotificationType.CV_PROCESSED,
                "Le CV de " + name + " a été traité et classé automatiquement.",
                cv.getId(), "CurriculumVitae");
    }

    private SeniorityLevel classifySeniority(Integer years) {
        int y = years == null ? 0 : years;
        if (y < 1) return SeniorityLevel.JUNIOR;
        if (y < 3) return SeniorityLevel.CONFIRMED;
        if (y < 7) return SeniorityLevel.SENIOR;
        return SeniorityLevel.EXPERT;
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
