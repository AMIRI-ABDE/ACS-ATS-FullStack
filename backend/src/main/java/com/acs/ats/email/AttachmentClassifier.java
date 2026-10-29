package com.acs.ats.email;

import com.acs.ats.enums.AttachmentType;
import com.acs.ats.service.CvTextExtractor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Classifie une pièce jointe reçue par email : CV, lettre de motivation,
 * diplôme, ambiguë ou à ignorer.
 *
 * Cascade en trois niveaux, du moins coûteux au plus coûteux :
 *  1. Structure — extension, taille, marque d'attachement inline.
 *  2. Nom de fichier — marqueurs explicites après normalisation.
 *  3. Contenu textuel — dictionnaires de marqueurs et signaux statistiques.
 *
 * Règle centrale : un document ambigu n'est jamais écarté. Il est classé en
 * {@code UNKNOWN} pour ingestion et revue humaine. Le pire résultat d'un ATS
 * serait de perdre une candidature.
 *
 * Les seuils numériques (taille minimale, différentiel de score) sont exprimés
 * en constantes commentées pour rester ajustables sans changer la structure
 * du code.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AttachmentClassifier {

    /**
     * Seuil minimal en octets. Un PDF ou DOCX en-dessous est presque toujours
     * un logo ou une signature. Fixé à 10 Ko : certains PDF fortement
     * compressés (compression 4:1 ou plus) descendent sous 20 Ko sans être
     * pour autant des logos.
     */
    private static final int MIN_BYTES = 10_240;

    /** Écart minimal entre le score CV et le score lettre pour trancher. En-dessous, UNKNOWN. */
    private static final int DECISION_MARGIN = 2;

    private static final List<String> CV_NAME_MARKERS = List.of(
            "cv", "resume", "curriculum", "vitae");

    private static final List<String> COVER_LETTER_NAME_MARKERS = List.of(
            "lm", "lettre", "motivation", "cover", "letter");

    private static final List<String> CERTIFICATE_NAME_MARKERS = List.of(
            "diplome", "attestation", "certificat", "certificate", "diploma",
            "releve", "notes", "transcript");

    /** Titres de rubriques typiques d'un CV. */
    private static final List<String> CV_CONTENT_MARKERS = List.of(
            "experience professionnelle", "formation", "competences", "diplome",
            "langues", "certifications", "parcours", "education", "skills",
            "work experience", "professional experience");

    /** Formules typiques d'une lettre de motivation. */
    private static final List<String> COVER_LETTER_CONTENT_MARKERS = List.of(
            "madame, monsieur", "a l'attention de", "objet :", "dear sir",
            "je vous prie d'agreer", "veuillez agreer", "salutations distinguees",
            "cordialement", "sincerely", "ma candidature", "le poste de",
            "votre entreprise", "je souhaite", "je suis convaincu");

    /** Périodes datées : signal fort de CV, presque absent d'une lettre. */
    private static final Pattern DATE_RANGE_PATTERN = Pattern.compile(
            "((?:19|20)\\d{2})\\s*[-–—à]\\s*((?:19|20)\\d{2}|present|actuel|current)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern FIRST_PERSON_PATTERN = Pattern.compile(
            "\\b(je|j'|mon|ma|mes)\\b", Pattern.CASE_INSENSITIVE);

    private final CvTextExtractor textExtractor;

    /**
     * @param bytes            contenu de la pièce jointe
     * @param originalFileName nom original (peut être {@code null})
     * @param inline           vrai si l'attachement est marqué inline (Content-ID
     *                         présent, ou Content-Disposition inline) — presque
     *                         toujours un logo ou une image de signature
     */
    public AttachmentType classify(byte[] bytes, String originalFileName, boolean inline) {
        // ---- Niveau 1 : structure ----
        String extension = extension(originalFileName);
        boolean isValidDocument = List.of("pdf", "docx", "doc").contains(extension);

        // Gmail marque parfois inline des CV glissés-déposés directement dans
        // le corps du message. On ne rejette donc inline que si l'extension
        // n'est pas déjà celle d'un vrai document — sinon on continue
        // l'analyse normale.
        if (inline && !isValidDocument) {
            log.debug("Pièce jointe inline non-document ignorée : {}", originalFileName);
            return AttachmentType.IGNORED;
        }
        if (!isValidDocument) {
            log.debug("Extension non candidate ignorée : {}", originalFileName);
            return AttachmentType.IGNORED;
        }
        if (bytes == null || bytes.length < MIN_BYTES) {
            log.debug("Pièce jointe trop petite ({} octets) ignorée : {}",
                    bytes == null ? 0 : bytes.length, originalFileName);
            return AttachmentType.IGNORED;
        }

        // ---- Niveau 2 : nom de fichier ----
        String slug = slugify(originalFileName);
        boolean nameSaysCv = containsWord(slug, CV_NAME_MARKERS);
        boolean nameSaysLetter = containsWord(slug, COVER_LETTER_NAME_MARKERS);
        boolean nameSaysCertificate = containsWord(slug, CERTIFICATE_NAME_MARKERS);

        // Le nom seul décide uniquement si un seul marqueur est présent. En cas
        // de conflit (rare mais existant : "CV_lettre_motivation.pdf"), on
        // laisse le niveau 3 arbitrer.
        if (nameSaysCertificate && !nameSaysCv && !nameSaysLetter) {
            return AttachmentType.CERTIFICATE;
        }

        // ---- Niveau 3 : contenu ----
        String rawText;
        try {
            rawText = textExtractor.extractText(new ByteArrayInputStream(bytes), originalFileName);
        } catch (RuntimeException e) {
            // PDF scanné ou fichier corrompu : on retombe sur ce que dit le nom.
            log.debug("Extraction impossible ({}), repli sur le nom", e.getMessage());
            if (nameSaysCv && !nameSaysLetter) return AttachmentType.CV;
            if (nameSaysLetter && !nameSaysCv) return AttachmentType.COVER_LETTER;
            return AttachmentType.UNKNOWN;
        }

        String normalized = normalize(rawText);
        int cvScore = score(normalized, CV_CONTENT_MARKERS);
        int letterScore = score(normalized, COVER_LETTER_CONTENT_MARKERS);
        int certificateScore = score(normalized, CERTIFICATE_NAME_MARKERS);

        // Signaux statistiques : dates et première personne — indépendants de la langue des dictionnaires.
        int dateHits = countMatches(DATE_RANGE_PATTERN, normalized);
        int firstPersonHits = countMatches(FIRST_PERSON_PATTERN, rawText);   // rawText car l'apostrophe compte
        int lineCount = Math.max(1, rawText.split("\n").length);
        int avgLineLength = rawText.length() / lineCount;

        // Un CV est saturé de dates ; une lettre en contient rarement.
        if (dateHits >= 3) cvScore += 2;
        // Une lettre est écrite en "je" du début à la fin ; un CV, presque jamais.
        if (firstPersonHits >= 5) letterScore += 2;
        // Lignes longues = phrases entières = lettre ; lignes courtes = rubriques = CV.
        if (avgLineLength > 60) letterScore += 1;
        else cvScore += 1;

        // Coup de pouce basé sur le nom quand le contenu ne tranche pas seul.
        if (nameSaysCv) cvScore += 1;
        if (nameSaysLetter) letterScore += 1;

        log.debug("Scores pour {} — CV={} lettre={} certificat={} dates={} 1ère-personne={} ligne-moy={}",
                originalFileName, cvScore, letterScore, certificateScore,
                dateHits, firstPersonHits, avgLineLength);

        // Certificat clairement dominant.
        if (certificateScore > cvScore + DECISION_MARGIN
                && certificateScore > letterScore + DECISION_MARGIN) {
            return AttachmentType.CERTIFICATE;
        }

        // Écart trop faible : on préserve la candidature en la classant UNKNOWN.
        if (Math.abs(cvScore - letterScore) < DECISION_MARGIN) {
            return AttachmentType.UNKNOWN;
        }
        return cvScore > letterScore ? AttachmentType.CV : AttachmentType.COVER_LETTER;
    }

    // ---------- Helpers ----------

    private static String extension(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** Normalise un nom de fichier : minuscules, sans accents, séparateurs = espaces. */
    static String slugify(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        String base = dot >= 0 ? name.substring(0, dot) : name;
        String ascii = Normalizer.normalize(base, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return ascii.toLowerCase(Locale.ROOT).replaceAll("[_\\-.]+", " ");
    }

    /** Normalise un texte pour la comparaison de marqueurs (sans casse, sans accents). */
    static String normalize(String text) {
        if (text == null) return "";
        String ascii = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return ascii.toLowerCase(Locale.ROOT);
    }

    /** Comparaison sur mots entiers (frontière de mot) — évite les faux positifs "cv" dans "curriculum". */
    private static boolean containsWord(String haystack, List<String> words) {
        for (String w : words) {
            if (Pattern.compile("\\b" + Pattern.quote(w) + "\\b").matcher(haystack).find()) {
                return true;
            }
        }
        return false;
    }

    private static int score(String text, List<String> markers) {
        int score = 0;
        for (String marker : markers) {
            if (text.contains(marker)) score++;
        }
        return score;
    }

    private static int countMatches(Pattern p, String text) {
        if (text == null) return 0;
        var m = p.matcher(text);
        int n = 0;
        while (m.find()) n++;
        return n;
    }
}
