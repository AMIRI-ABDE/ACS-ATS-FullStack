package com.acs.ats.event;

import com.acs.ats.service.CvParsingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Déclenche le parsing d'un CV une fois la transaction d'upload validée
 * (EF-3.3).
 *
 * COMMENT : {@code @TransactionalEventListener} avec la phase AFTER_COMMIT
 * demande à Spring d'enregistrer une synchronisation sur la transaction
 * courante et de n'exécuter la méthode qu'une fois le commit effectué. Le CV
 * est donc garanti visible en base lorsque le parsing démarre.
 *
 * Conséquence voulue : si la transaction d'upload échoue et est annulée,
 * l'événement n'est jamais consommé — aucun parsing n'est lancé sur un CV
 * qui n'existe pas. Ce comportement était impossible à obtenir avec un appel
 * direct depuis le service.
 *
 * Le listener est un bean distinct de {@link CvParsingService} : l'appel à
 * une méthode {@code @Async} doit traverser le proxy Spring, ce qui n'est le
 * cas que lorsqu'il provient d'un autre bean.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CvUploadedEventListener {

    private final CvParsingService cvParsingService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCvUploaded(CvUploadedEvent event) {
        log.debug("Transaction d'upload validée — démarrage du parsing du CV {}", event.cvId());
        cvParsingService.parseAsync(event.cvId());
    }
}
