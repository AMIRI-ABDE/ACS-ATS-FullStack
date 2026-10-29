package com.acs.ats.enums;

/**
 * Statut de sélection RH d'un CV (EF-1.6, EF-1.7).
 * PENDING    : pas encore évalué
 * FLAGGED    : signalé pour écart aux critères objectifs (automatique)
 * SHORTLISTED: présélectionné par le chargé de recrutement
 * REJECTED   : écarté par le chargé de recrutement (réversible, tracé)
 * RETAINED   : retenu par le chargé de recrutement
 */
public enum SelectionStatus {
    PENDING,
    FLAGGED,
    SHORTLISTED,
    REJECTED,
    RETAINED
}
