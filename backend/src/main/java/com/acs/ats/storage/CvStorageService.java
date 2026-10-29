package com.acs.ats.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Contrat d'accès au dépôt de fichiers CV.
 *
 * Pourquoi une abstraction : le stockage physique n'est pas une préoccupation
 * de la logique métier. L'implémentation actuelle range les fichiers sur le
 * disque local, mais un futur déploiement en cluster ou en conteneur imposera
 * un stockage objet (MinIO, S3) sans qu'un seul service métier n'ait à changer.
 * C'est le même patron que celui appliqué à {@code CalendarConnector} et au
 * futur service IA : une interface, des implémentations interchangeables.
 *
 * La clé retournée par {@code store} est opaque : les appelants la stockent
 * en base et la présentent à {@code retrieve} et {@code delete}. Ils n'ont
 * jamais à connaître le chemin physique ni le format de nommage.
 */
public interface CvStorageService {

    /**
     * Enregistre un fichier reçu et retourne sa clé de stockage.
     *
     * @param file        fichier multipart
     * @param firstName   prénom du candidat (peut être {@code null})
     * @param lastName    nom du candidat (peut être {@code null})
     * @return clé opaque à persister en base
     */
    String store(MultipartFile file, String firstName, String lastName);

    /**
     * Enregistre un fichier reçu depuis un canal non-HTTP (email, connecteur).
     *
     * @param bytes            contenu binaire
     * @param originalFileName nom d'origine, utile pour l'extension
     * @param firstName        prénom du candidat (peut être {@code null})
     * @param lastName         nom du candidat (peut être {@code null})
     * @return clé opaque à persister en base
     */
    String store(byte[] bytes, String originalFileName, String firstName, String lastName);

    /** Charge le fichier associé à une clé, sous forme de Resource lisible. */
    Resource retrieve(String storageKey);

    /**
     * Supprime le fichier associé à une clé — nécessaire pour l'exercice du
     * droit à l'effacement (RGPD art. 17) et le cycle de vie EF-4.5.
     * L'opération est idempotente : supprimer une clé inexistante n'est pas
     * une erreur.
     */
    void delete(String storageKey);
}
