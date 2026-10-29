package com.acs.ats.enums;

/**
 * Classification d'une pièce jointe reçue par email.
 *
 * Le connecteur email reçoit tout : CV, lettre de motivation, diplôme, logo
 * de signature. Chaque pièce jointe est évaluée par {@code AttachmentClassifier}
 * qui décide de son sort d'après une cascade de trois niveaux
 * (structure du message, nom du fichier, contenu textuel).
 *
 * Aucune valeur n'implique un rejet définitif : un {@code UNKNOWN} est ingéré
 * comme CV et signalé pour revue humaine — le pire résultat serait de perdre
 * une candidature.
 */
public enum AttachmentType {
    /** Curriculum vitae identifié avec certitude. */
    CV,

    /** Lettre de motivation identifiée avec certitude. */
    COVER_LETTER,

    /** Diplôme, attestation, certificat, relevé de notes. */
    CERTIFICATE,

    /** Ambigu : signaux trop faibles ou contradictoires. Traité comme CV et signalé. */
    UNKNOWN,

    /** Écarté par le filtre structurel : logo, signature, fichier trop petit. */
    IGNORED
}
