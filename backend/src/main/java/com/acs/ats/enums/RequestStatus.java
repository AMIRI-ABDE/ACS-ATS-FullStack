package com.acs.ats.enums;

/**
 * États d'avancement d'une demande de recrutement (EF-2.3).
 * en attente → en cours de traitement → clôturée
 */
public enum RequestStatus {
    PENDING,
    IN_PROGRESS,
    CLOSED
}
