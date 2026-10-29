-- =============================================================
-- Atlas ATS — V2 : Recherche par similarité textuelle (TF-IDF)
-- Migration strictement additive : colonne nullable, aucune donnée
-- existante affectée, aucun endpoint existant modifié.
-- =============================================================

ALTER TABLE curriculum_vitae ADD COLUMN raw_text TEXT;

COMMENT ON COLUMN curriculum_vitae.raw_text IS
    'Texte brut extrait par le parsing interne (PDFBox/POI). Alimente la '
    'recherche par similarité TF-IDF (CvSemanticSearchService) ; remplacé '
    'à terme par une représentation vectorielle pgvector (SRS §5.1/§5.2).';
