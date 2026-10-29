-- =============================================================
-- Atlas ATS — V3 : Traçabilité du canal d'origine et clé de stockage
--
-- Migration strictement additive et rétrocompatible.
--
-- 1. Colonne 'source' : d'où provient le CV (WEB_FORM, EMAIL, CANDIDATE_PORTAL).
--    Alimente EF-1.5 (traçabilité) et permet le filtrage par canal.
--    Valeur par défaut WEB_FORM pour les enregistrements existants — c'était
--    le seul canal disponible avant cette version.
--
-- 2. Colonne 'storage_key' : identifiant opaque du fichier dans le stockage.
--    stored_file_path portait jusqu'ici un chemin absolu, ce qui liait la
--    base à un déploiement particulier. La clé est indépendante du support
--    (disque local, futur S3/MinIO) : le service de stockage la résout au
--    moment de la lecture. Ancienne colonne conservée pour compatibilité,
--    marquée comme dépréciée par un commentaire.
-- =============================================================

ALTER TABLE curriculum_vitae
    ADD COLUMN source VARCHAR(30) NOT NULL DEFAULT 'WEB_FORM';

CREATE INDEX idx_cv_source ON curriculum_vitae(source);

ALTER TABLE curriculum_vitae
    ADD COLUMN storage_key VARCHAR(500);

COMMENT ON COLUMN curriculum_vitae.source IS
    'Canal d''origine du CV (EF-1.5). Voir enum CvSource.';

COMMENT ON COLUMN curriculum_vitae.storage_key IS
    'Clé opaque dans le service de stockage (voir CvStorageService). '
    'Remplace stored_file_path, qui reste renseigné pour les CV antérieurs '
    'à la V3 mais n''est plus utilisé pour les nouveaux enregistrements.';
