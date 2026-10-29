package com.acs.ats.storage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;

/**
 * Implémentation disque local du service de stockage.
 *
 * Format de nommage : {@code <Nom>_<Prenom>_<8-car-uuid>.<ext>}
 * — Exemple : {@code BENALI_Hafsa_a1b2c3d4.pdf}.
 *
 * Choix du nommage :
 *  - Prénom / nom présents ⇒ le fichier est identifiable d'un coup d'œil
 *    quand la RH ouvre le dossier serveur pour un audit ou une exportation
 *    manuelle.
 *  - Suffixe UUID (8 caractères) ⇒ deux CV pour le même candidat n'entrent
 *    jamais en collision, sans exposer un UUID complet illisible.
 *  - Normalisation ASCII et suppression des caractères spéciaux ⇒ compatibilité
 *    Windows / Linux / macOS et absence d'injection de chemin
 *    ({@code ../}, séparateurs, unicode piégeux).
 *  - Nom en premier, prénom ensuite ⇒ tri alphabétique du dossier par nom
 *    de famille, comme un annuaire.
 *  - Si nom et prénom manquent ⇒ retombée sur {@code cv_<uuid>.ext},
 *    aucun échec d'écriture.
 */
@Component
@Slf4j
public class LocalCvStorage implements CvStorageService {

    private final Path rootDir;

    public LocalCvStorage(@Value("${ats.upload.cv-directory}") String rootDir) {
        this.rootDir = Paths.get(rootDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    void ensureDirectoryExists() {
        try {
            Files.createDirectories(rootDir);
            log.info("Dossier de stockage des CV : {}", rootDir);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de créer le dossier de stockage : " + rootDir, e);
        }
    }

    @Override
    public String store(MultipartFile file, String firstName, String lastName) {
        try {
            return storeInternal(file.getBytes(), file.getOriginalFilename(), firstName, lastName);
        } catch (IOException e) {
            throw new StorageException("Échec de la lecture du fichier reçu", e);
        }
    }

    @Override
    public String store(byte[] bytes, String originalFileName, String firstName, String lastName) {
        return storeInternal(bytes, originalFileName, firstName, lastName);
    }

    private String storeInternal(byte[] bytes, String originalFileName, String firstName, String lastName) {
        String filename = buildFilename(firstName, lastName, originalFileName);
        Path target = rootDir.resolve(filename);

        // Défense en profondeur : refuser toute clé qui sortirait du dossier
        // racine (par un caractère résiduel après normalisation, un lien
        // symbolique, etc.). Un simple contains("..") ne suffit pas.
        if (!target.normalize().startsWith(rootDir)) {
            throw new StorageException("Chemin cible hors du dossier de stockage : " + filename);
        }

        try {
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            log.info("Fichier CV enregistré : {}", filename);
            return filename;
        } catch (IOException e) {
            throw new StorageException("Échec de l'écriture du fichier " + filename, e);
        }
    }

    @Override
    public Resource retrieve(String storageKey) {
        Path path = resolveKey(storageKey);
        try {
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new StorageException("Fichier introuvable ou illisible : " + storageKey);
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new StorageException("Clé de stockage invalide : " + storageKey, e);
        }
    }

    @Override
    public void delete(String storageKey) {
        Path path = resolveKey(storageKey);
        try {
            boolean deleted = Files.deleteIfExists(path);
            log.info("Suppression fichier {} : {}", storageKey, deleted ? "effectuée" : "déjà absent");
        } catch (IOException e) {
            throw new StorageException("Échec de la suppression du fichier " + storageKey, e);
        }
    }

    // ---------- Helpers ----------

    private Path resolveKey(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new StorageException("Clé de stockage nulle ou vide");
        }
        Path resolved = rootDir.resolve(storageKey).normalize();
        // Même garde qu'à l'écriture : empêche une lecture hors du dossier.
        if (!resolved.startsWith(rootDir)) {
            throw new StorageException("Clé de stockage hors du dossier racine : " + storageKey);
        }
        return resolved;
    }

    /**
     * Construit un nom de fichier lisible et sûr.
     * Format : {@code <NOM>_<Prenom>_<8-car-uuid>.<ext>}, avec repli
     * {@code cv_<uuid>.<ext>} si l'identité du candidat n'est pas connue.
     */
    String buildFilename(String firstName, String lastName, String originalFileName) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String extension = extractExtension(originalFileName);

        String nameSlug = sanitize(lastName);
        String firstSlug = sanitize(firstName);

        StringBuilder base = new StringBuilder();
        if (!nameSlug.isEmpty()) {
            base.append(nameSlug.toUpperCase(Locale.ROOT));
        }
        if (!firstSlug.isEmpty()) {
            if (base.length() > 0) base.append('_');
            base.append(capitalize(firstSlug));
        }
        if (base.length() == 0) {
            base.append("cv");
        }

        return base + "_" + suffix + extension;
    }

    /**
     * Retire accents, caractères non ASCII, ponctuation et espaces.
     * Objectif : produire un fragment de nom de fichier sûr sur les trois
     * grandes familles de systèmes de fichiers, quel que soit l'alphabet
     * d'origine du candidat.
     */
    static String sanitize(String input) {
        if (input == null) return "";
        String normalized = Normalizer.normalize(input.trim(), Normalizer.Form.NFD);
        String ascii = normalized.replaceAll("\\p{M}", "");        // enlève les diacritiques
        return ascii.replaceAll("[^A-Za-z0-9]", "");                // ne conserve que lettres et chiffres
    }

    static String capitalize(String input) {
        if (input.isEmpty()) return input;
        return Character.toUpperCase(input.charAt(0))
                + input.substring(1).toLowerCase(Locale.ROOT);
    }

    static String extractExtension(String originalFileName) {
        if (originalFileName == null) return "";
        int dot = originalFileName.lastIndexOf('.');
        if (dot < 0 || dot == originalFileName.length() - 1) return "";
        String ext = originalFileName.substring(dot).toLowerCase(Locale.ROOT);
        // Sanitize l'extension aussi — un nom d'origine hostile pourrait y injecter des slashes.
        return ext.matches("\\.[a-z0-9]{1,10}") ? ext : "";
    }
}
