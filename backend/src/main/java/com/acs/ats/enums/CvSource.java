package com.acs.ats.enums;

/**
 * Canal d'origine d'un curriculum vitae (EF-1.5, EF-3.1).
 *
 * Plusieurs canaux existent (formulaire RH interne, boîte email captée,
 * futur portail candidat) mais tous alimentent le même service d'ingestion.
 * Persister la source sert la traçabilité RGPD et permet à la RH de savoir
 * comment le candidat est entré dans le système.
 */
public enum CvSource {
    /** Formulaire interne de la plateforme, saisie par un utilisateur RH ou manager. */
    WEB_FORM,

    /** Boîte email captée par le connecteur IMAP. */
    EMAIL,

    /** Portail candidat public (EF-4.4, hors périmètre V1 fonctionnel). */
    CANDIDATE_PORTAL
}
