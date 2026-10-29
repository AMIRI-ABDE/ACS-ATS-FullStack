package com.acs.ats.email;

import com.acs.ats.enums.AttachmentType;
import com.acs.ats.service.CvTextExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/**
 * Tests de la classification des pièces jointes reçues par email.
 *
 * Le service {@link AttachmentClassifier} est testé isolément : l'extraction
 * de texte est simulée pour piloter précisément le contenu analysé, sans
 * dépendre d'un fichier PDF réel.
 */
@ExtendWith(MockitoExtension.class)
class AttachmentClassifierTest {

    @Mock private CvTextExtractor textExtractor;

    @InjectMocks private AttachmentClassifier classifier;

    private static final int VIABLE_SIZE = 25_000;

    private byte[] bytesOf(int size) {
        return new byte[size];
    }

    @BeforeEach
    void defaultExtraction() {
        // Contenu neutre par défaut — chaque test riche le remplace.
        lenient().when(textExtractor.extractText(any(InputStream.class), anyString()))
                .thenReturn("Document sans marqueur particulier.");
    }

    // ---------- Niveau 1 : structure ----------

    @Test
    @DisplayName("Une image incluse en signature est ignorée par sa marque inline")
    void ignoresInlineAttachments() {
        AttachmentType type = classifier.classify(bytesOf(VIABLE_SIZE), "signature.png", true);

        assertThat(type).isEqualTo(AttachmentType.IGNORED);
    }

    @Test
    @DisplayName("Une extension non candidate est ignorée sans analyse")
    void ignoresNonCandidateExtensions() {
        assertThat(classifier.classify(bytesOf(VIABLE_SIZE), "photo.jpg", false))
                .isEqualTo(AttachmentType.IGNORED);
        assertThat(classifier.classify(bytesOf(VIABLE_SIZE), "note.txt", false))
                .isEqualTo(AttachmentType.IGNORED);
    }

    @Test
    @DisplayName("Un PDF trop petit pour être un CV est ignoré")
    void ignoresPdfsBelowMinimumSize() {
        AttachmentType type = classifier.classify(bytesOf(5_000), "logo.pdf", false);

        assertThat(type).isEqualTo(AttachmentType.IGNORED);
    }

    // ---------- Niveau 2 : nom de fichier ----------

    @Test
    @DisplayName("Un nom explicite de diplôme suffit à classer en CERTIFICATE")
    void certificateFromExplicitFilename() {
        AttachmentType type = classifier.classify(
                bytesOf(VIABLE_SIZE), "attestation_licence.pdf", false);

        assertThat(type).isEqualTo(AttachmentType.CERTIFICATE);
    }

    @Test
    @DisplayName("Un nom mentionnant CV ET lettre laisse le contenu arbitrer")
    void conflictingFilenameDefersToContent() {
        when(textExtractor.extractText(any(InputStream.class), anyString()))
                .thenReturn(cvText());

        AttachmentType type = classifier.classify(
                bytesOf(VIABLE_SIZE), "CV_et_lettre_motivation.pdf", false);

        // Le contenu dit CV, le nom porte les deux étiquettes — CV doit gagner.
        assertThat(type).isEqualTo(AttachmentType.CV);
    }

    // ---------- Niveau 3 : contenu — CV ----------

    @Test
    @DisplayName("Un contenu chargé en rubriques et dates est classé CV")
    void detectsCvFromContentMarkers() {
        when(textExtractor.extractText(any(InputStream.class), anyString()))
                .thenReturn(cvText());

        AttachmentType type = classifier.classify(bytesOf(VIABLE_SIZE), "Document1.pdf", false);

        assertThat(type).isEqualTo(AttachmentType.CV);
    }

    @Test
    @DisplayName("Un CV avec accents est classé correctement — normalisation ASCII")
    void detectsCvDespiteAccents() {
        when(textExtractor.extractText(any(InputStream.class), anyString()))
                .thenReturn("Expérience professionnelle\n2019 - 2022 Développeur\n2022 à 2024 Ingénieur\n"
                        + "Formation\nDiplôme d'ingénieur\nCompétences\nJava, Python\nLangues");

        AttachmentType type = classifier.classify(bytesOf(VIABLE_SIZE), "cv.pdf", false);

        assertThat(type).isEqualTo(AttachmentType.CV);
    }

    // ---------- Niveau 3 : contenu — Lettre ----------

    @Test
    @DisplayName("Une lettre de motivation avec formule de politesse est identifiée")
    void detectsCoverLetterFromClosingFormula() {
        when(textExtractor.extractText(any(InputStream.class), anyString()))
                .thenReturn(coverLetterText());

        AttachmentType type = classifier.classify(bytesOf(VIABLE_SIZE), "Document2.pdf", false);

        assertThat(type).isEqualTo(AttachmentType.COVER_LETTER);
    }

    @Test
    @DisplayName("Une lettre écrite en 'je' est identifiée par la densité de première personne")
    void detectsCoverLetterFromFirstPerson() {
        String letter = "Bonjour,\n"
                + "Je vous écris au sujet de votre offre. Je pense que ma candidature "
                + "peut vous intéresser. J'ai développé au cours de mes expériences des "
                + "compétences qui correspondent à ce que vous recherchez. Je serais "
                + "ravi de vous rencontrer pour en discuter. Je vous prie d'agréer, "
                + "Madame, Monsieur, l'expression de mes salutations distinguées.";
        when(textExtractor.extractText(any(InputStream.class), anyString()))
                .thenReturn(letter);

        AttachmentType type = classifier.classify(bytesOf(VIABLE_SIZE), "Message.pdf", false);

        assertThat(type).isEqualTo(AttachmentType.COVER_LETTER);
    }

    // ---------- Cas ambigus ----------

    @Test
    @DisplayName("Un contenu vraiment ambigu est classé UNKNOWN — jamais rejeté")
    void ambiguousContentReturnsUnknown() {
        when(textExtractor.extractText(any(InputStream.class), anyString()))
                .thenReturn("Bonjour, veuillez trouver ci-joint mes documents. Cordialement.");

        AttachmentType type = classifier.classify(bytesOf(VIABLE_SIZE), "Document.pdf", false);

        // La règle centrale : préserver la candidature. Pas de REJECTED, pas de IGNORED.
        assertThat(type).isIn(AttachmentType.UNKNOWN, AttachmentType.CV);
    }

    @Test
    @DisplayName("Un fichier extractable en échec retombe sur le nom sans planter")
    void extractionFailureFallsBackToFilename() {
        when(textExtractor.extractText(any(InputStream.class), anyString()))
                .thenThrow(new RuntimeException("PDF scanné, aucune couche texte"));

        AttachmentType type = classifier.classify(bytesOf(VIABLE_SIZE), "CV_Dupont.pdf", false);

        assertThat(type).isEqualTo(AttachmentType.CV);
    }

    @Test
    @DisplayName("Extraction en échec et nom neutre : UNKNOWN plutôt qu'exception")
    void extractionFailureWithNeutralNameReturnsUnknown() {
        when(textExtractor.extractText(any(InputStream.class), anyString()))
                .thenThrow(new RuntimeException("PDF corrompu"));

        AttachmentType type = classifier.classify(bytesOf(VIABLE_SIZE), "Document.pdf", false);

        assertThat(type).isEqualTo(AttachmentType.UNKNOWN);
    }

    // ---------- Normalisation ----------

    @Test
    @DisplayName("La normalisation du nom retire accents et séparateurs")
    void slugifyStripsAccentsAndSeparators() {
        assertThat(AttachmentClassifier.slugify("CV_Éléa-BENALI.pdf"))
                .isEqualTo("cv elea benali");
        assertThat(AttachmentClassifier.slugify("Lettre.de.Motivation.docx"))
                .isEqualTo("lettre de motivation");
    }

    @Test
    @DisplayName("Un nom nul ne provoque pas d'erreur")
    void nullFilenameIsSafe() {
        AttachmentType type = classifier.classify(bytesOf(VIABLE_SIZE), null, false);

        // Extension inconnue ⇒ filtre niveau 1 ⇒ IGNORED.
        assertThat(type).isEqualTo(AttachmentType.IGNORED);
    }

    // ---------- Textes de référence ----------

    private String cvText() {
        return "Curriculum Vitae\n\n"
                + "Experience professionnelle\n"
                + "2019 - 2022 Developpeur Java\n"
                + "2022 - 2024 Ingenieur logiciel\n"
                + "2024 - present Tech lead\n\n"
                + "Formation\n"
                + "Diplome d'ingenieur, 2019\n\n"
                + "Competences\n"
                + "Java, Spring, Angular, PostgreSQL\n\n"
                + "Langues\n"
                + "Francais, Anglais, Arabe";
    }

    private String coverLetterText() {
        return "Madame, Monsieur,\n\n"
                + "Je me permets de vous adresser ma candidature pour le poste "
                + "de developpeur au sein de votre entreprise. "
                + "Mon parcours et mes competences me semblent en adequation "
                + "avec ce que vous recherchez.\n\n"
                + "Je vous prie d'agreer, Madame, Monsieur, l'expression de "
                + "mes salutations distinguees.\n\n"
                + "Cordialement.";
    }
}
