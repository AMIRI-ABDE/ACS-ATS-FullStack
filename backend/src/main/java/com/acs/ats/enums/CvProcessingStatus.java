package com.acs.ats.enums;

/**
 * Statut de traitement technique du CV (EF-3.3, EF-3.4).
 * RECEIVED        : fichier reçu, pas encore envoyé au service IA
 * PROCESSING      : envoyé au service IA, réponse en attente
 * PROCESSED       : extraction IA terminée avec succès
 * QUEUED_FOR_RETRY : timeout IA, placé en file d'attente pour retraitement
 * ERROR           : échec définitif après N tentatives
 */
public enum CvProcessingStatus {
    RECEIVED,
    PROCESSING,
    PROCESSED,
    QUEUED_FOR_RETRY,
    ERROR
}
