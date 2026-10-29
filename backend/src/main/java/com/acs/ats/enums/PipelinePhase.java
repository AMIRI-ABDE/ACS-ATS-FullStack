package com.acs.ats.enums;

/**
 * Phases du pipeline de recrutement (EF-4.3, SRS §3.5).
 * réception → présélection → entretien → décision → intégration
 */
public enum PipelinePhase {
    RECEPTION,
    PRESELECTION,
    INTERVIEW,
    DECISION,
    INTEGRATION
}
