package com.acs.ats.service;

import com.acs.ats.entity.CurriculumVitae;
import com.acs.ats.enums.CvProcessingStatus;
import com.acs.ats.repository.CvRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Planificateur de retraitement des CV en file d'attente (EF-3.4, US-11).
 *
 * Scanne périodiquement les CV au statut QUEUED_FOR_RETRY et relance leur
 * parsing via {@link CvParsingService}, dans la limite du nombre maximal de
 * tentatives configuré (ats.cv-parsing.max-retries). Volontairement placé
 * dans une classe distincte de CvParsingService : appeler parseAsync depuis
 * un autre bean garantit que le proxy Spring @Async s'applique (un appel
 * interne à 'this.parseAsync(...)' depuis la même classe serait exécuté de
 * façon synchrone et bloquerait le thread du planificateur).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CvRetryScheduler {

    private final CvRepository cvRepository;
    private final CvParsingService cvParsingService;

    @Value("${ats.cv-parsing.max-retries}")
    private int maxRetries;

    @Scheduled(fixedDelayString = "${ats.cv-parsing.retry-scan-interval-ms}")
    public void retryQueuedCvs() {
        List<CurriculumVitae> queued = cvRepository.findByProcessingStatusAndRetryCountLessThan(
                CvProcessingStatus.QUEUED_FOR_RETRY, maxRetries);

        if (queued.isEmpty()) {
            return;
        }

        log.info("Retraitement planifié : {} CV en file d'attente", queued.size());
        for (CurriculumVitae cv : queued) {
            cvParsingService.parseAsync(cv.getId());
        }
    }
}
