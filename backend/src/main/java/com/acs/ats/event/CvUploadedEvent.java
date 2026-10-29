package com.acs.ats.event;

/**
 * Événement métier publié à l'issue de l'enregistrement d'un CV (EF-3.1).
 *
 * POURQUOI cet événement existe :
 * l'upload s'exécute dans une transaction. Déclencher directement le parsing
 * asynchrone depuis cette transaction crée une situation de concurrence : le
 * thread de parsing ouvre sa propre transaction et peut interroger la base
 * AVANT que la transaction d'upload ait été validée. Le CV est alors
 * introuvable et le traitement est abandonné, laissant la candidature bloquée
 * au statut RECEIVED.
 *
 * L'événement découple la publication (dans la transaction) de la
 * consommation (après validation) — voir {@link CvUploadedEventListener}.
 *
 * @param cvId identifiant du CV enregistré
 */
public record CvUploadedEvent(Long cvId) {
}
