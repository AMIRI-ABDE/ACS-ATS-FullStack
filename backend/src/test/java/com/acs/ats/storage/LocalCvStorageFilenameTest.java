package com.acs.ats.storage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests du nommage de fichier : lisibilité, sécurité, unicité.
 *
 * Le format est {@code <NOM>_<Prenom>_<8-car-uuid>.<ext>}, avec repli
 * {@code cv_<uuid>.<ext>} en l'absence d'identité.
 */
class LocalCvStorageFilenameTest {

    private final LocalCvStorage storage = new LocalCvStorage("/tmp/never-touched");

    @Test
    @DisplayName("Le format nominal est NOM_Prenom_hash.ext")
    void nominalFormat() {
        String filename = storage.buildFilename("Hafsa", "Benali", "resume.pdf");

        assertThat(filename).matches("BENALI_Hafsa_[a-f0-9]{8}\\.pdf");
    }

    @Test
    @DisplayName("Les accents sont retirés pour garantir la compatibilité multi-OS")
    void stripsDiacritics() {
        String filename = storage.buildFilename("Éléa", "Benoît", "cv.docx");

        assertThat(filename).matches("BENOIT_Elea_[a-f0-9]{8}\\.docx");
    }

    @Test
    @DisplayName("Les caractères spéciaux sont retirés du nom")
    void stripsSpecialCharacters() {
        String filename = storage.buildFilename("Jean-Pierre", "O'Connor", "cv.pdf");

        // Tirets et apostrophes retirés — pas de risque d'injection de chemin.
        assertThat(filename).matches("OCONNOR_JeanPierre_[a-f0-9]{8}\\.pdf");
    }

    @Test
    @DisplayName("Sans identité, on retombe sur le préfixe générique cv")
    void fallsBackToGenericWhenIdentityMissing() {
        String filename = storage.buildFilename(null, null, "document.pdf");

        assertThat(filename).matches("cv_[a-f0-9]{8}\\.pdf");
    }

    @Test
    @DisplayName("Seul le prénom présent : le nom apparaît sans partie NOM")
    void handlesPartialIdentity() {
        String filename = storage.buildFilename("Hafsa", null, "cv.pdf");

        assertThat(filename).matches("Hafsa_[a-f0-9]{8}\\.pdf");
    }

    @Test
    @DisplayName("Une tentative de traversée de chemin dans le nom original est neutralisée")
    void rejectsPathTraversalInOriginalName() {
        String filename = storage.buildFilename("Hafsa", "Benali", "../../etc/passwd");

        // Extension "" (invalide) — le résultat n'a plus d'extension et est
        // toujours confiné au dossier racine.
        assertThat(filename).matches("BENALI_Hafsa_[a-f0-9]{8}");
        assertThat(filename).doesNotContain("..").doesNotContain("/");
    }

    @Test
    @DisplayName("Une extension bidon est rejetée")
    void rejectsForgedExtensions() {
        String weird = storage.buildFilename("Hafsa", "Benali", "cv.exe.pdf/../shell");

        // ".pdf/../shell" ne matche pas le motif d'extension propre : ignoré.
        assertThat(weird).doesNotContain("/").doesNotContain("..");
    }

    @Test
    @DisplayName("Deux appels successifs produisent des noms différents pour le même candidat")
    void guaranteesUniqueness() {
        String first = storage.buildFilename("Hafsa", "Benali", "cv.pdf");
        String second = storage.buildFilename("Hafsa", "Benali", "cv.pdf");

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    @DisplayName("La classe utilitaire sanitize retire tout ce qui n'est pas alphanumérique ASCII")
    void sanitizeStripsEverythingElse() {
        assertThat(LocalCvStorage.sanitize("Éléa-Marie")).isEqualTo("EleaMarie");
        assertThat(LocalCvStorage.sanitize("Hafsa/Benali")).isEqualTo("HafsaBenali");
        assertThat(LocalCvStorage.sanitize(null)).isEmpty();
        assertThat(LocalCvStorage.sanitize("   ")).isEmpty();
    }

    @Test
    @DisplayName("L'extraction d'extension valide accepte les formats attendus et rejette le reste")
    void extractExtensionRules() {
        assertThat(LocalCvStorage.extractExtension("cv.pdf")).isEqualTo(".pdf");
        assertThat(LocalCvStorage.extractExtension("cv.DOCX")).isEqualTo(".docx");
        assertThat(LocalCvStorage.extractExtension("noextension")).isEmpty();
        assertThat(LocalCvStorage.extractExtension("cv.")).isEmpty();
        assertThat(LocalCvStorage.extractExtension("cv.trop-longue-extension")).isEmpty();
    }
}
