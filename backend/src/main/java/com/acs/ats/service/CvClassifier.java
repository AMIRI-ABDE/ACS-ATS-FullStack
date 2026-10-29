package com.acs.ats.service;

import com.acs.ats.enums.Specialty;
import org.springframework.stereotype.Component;

import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Classification heuristique d'un CV à partir de son texte brut (EF-1.2,
 * EF-1.3, EF-3.3) : spécialité, compétences et années d'expérience.
 *
 * LIMITE CONNUE (documentée au rapport) : la classification repose sur un
 * dictionnaire de mots-clés codé en dur et des expressions régulières
 * simples — non paramétrable en base ni couvert par un moteur sémantique.
 * Elle constitue le socle fonctionnel de la V1 ; son remplacement par un
 * véritable service NLP/embeddings (SRS §5.1, §5.2 — pgvector) est prévu en
 * phase d'extension, sans changer le contrat de sortie (extractedData,
 * Candidate.specialty / seniorityLevel / skills).
 */
@Component
public class CvClassifier {

    private static final Map<Specialty, List<String>> SPECIALTY_KEYWORDS = Map.of(
            Specialty.CLOUD, List.of("cloud", "aws", "azure", "gcp", "kubernetes", "docker",
                    "devops", "terraform", "virtualisation", "iaas", "paas", "saas"),
            Specialty.DATA, List.of("data", "données", "machine learning", "data science",
                    "sql", "spark", "hadoop", "etl", "power bi", "tableau", "intelligence artificielle",
                    " ia ", "nlp", "deep learning", "big data"),
            Specialty.DEVELOPMENT, List.of("développeur", "developer", "java", "spring", "angular",
                    "react", "javascript", "typescript", "python", "c#", ".net", "php", "full stack",
                    "backend", "frontend", "développement logiciel"),
            Specialty.NETWORKS, List.of("réseau", "network", "cisco", "routeur", "switch",
                    "firewall", "tcp/ip", "vpn", "ccna", "administrateur réseau", "infrastructure réseau"),
            Specialty.HR, List.of("ressources humaines", "recrutement", "paie", "gestion des talents",
                    "sirh", " rh ")
    );

    /** Ex. "5 ans d'expérience", "3+ years of experience". */
    private static final Pattern EXPERIENCE_PATTERN = Pattern.compile(
            "(\\d{1,2})\\s*\\+?\\s*(?:ans?|années?|years?|yrs?)\\s*(?:d[e']\\s*)?(?:expérience|experience)?",
            Pattern.CASE_INSENSITIVE);

    /** Ex. "2019 - 2023", "2021 à présent". */
    private static final Pattern DATE_RANGE_PATTERN = Pattern.compile(
            "((?:19|20)\\d{2})\\s*[-–—à]\\s*((?:19|20)\\d{2}|présent|present|aujourd'hui|actuel|current)",
            Pattern.CASE_INSENSITIVE);

    public ClassificationResult classify(String rawText) {
        String text = " " + (rawText == null ? "" : rawText.toLowerCase()) + " ";

        Specialty specialty = scoreSpecialty(text);
        List<String> skills = matchSkills(text);
        Integer experience = estimateExperience(text);

        return new ClassificationResult(specialty, experience, skills);
    }

    private Specialty scoreSpecialty(String text) {
        Specialty best = Specialty.OTHER;
        int bestScore = 0;
        for (var entry : SPECIALTY_KEYWORDS.entrySet()) {
            int score = 0;
            for (String kw : entry.getValue()) {
                score += countOccurrences(text, kw);
            }
            if (score > bestScore) {
                bestScore = score;
                best = entry.getKey();
            }
        }
        return best;
    }

    private List<String> matchSkills(String text) {
        LinkedHashSet<String> found = new LinkedHashSet<>();
        outer:
        for (List<String> keywords : SPECIALTY_KEYWORDS.values()) {
            for (String kw : keywords) {
                if (text.contains(kw)) {
                    found.add(kw.trim());
                }
                if (found.size() >= 15) break outer;
            }
        }
        return new ArrayList<>(found);
    }

    private Integer estimateExperience(String text) {
        Integer fromPhrase = null;
        Matcher m = EXPERIENCE_PATTERN.matcher(text);
        while (m.find()) {
            int val = Integer.parseInt(m.group(1));
            if (val <= 50 && (fromPhrase == null || val > fromPhrase)) {
                fromPhrase = val;
            }
        }
        if (fromPhrase != null) {
            return fromPhrase;
        }

        int currentYear = Year.now().getValue();
        int totalYears = 0;
        Matcher dm = DATE_RANGE_PATTERN.matcher(text);
        while (dm.find()) {
            int start = Integer.parseInt(dm.group(1));
            String endToken = dm.group(2);
            int end = endToken.matches("\\d{4}") ? Integer.parseInt(endToken) : currentYear;
            if (end >= start && (end - start) <= 45) {
                totalYears += (end - start);
            }
        }
        return totalYears > 0 ? totalYears : null;
    }

    private int countOccurrences(String text, String keyword) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(keyword, idx)) != -1) {
            count++;
            idx += keyword.length();
        }
        return count;
    }

    public record ClassificationResult(Specialty specialty, Integer yearsOfExperience, List<String> skills) {

        /** Sérialisation JSON minimale — pas de dépendance Jackson requise ici. */
        public String toJson() {
            String skillsJson = skills.stream()
                    .map(s -> "\"" + s.replace("\"", "'") + "\"")
                    .reduce((a, b) -> a + "," + b)
                    .orElse("");
            return "{\"specialty\":\"" + specialty + "\",\"yearsOfExperience\":"
                    + (yearsOfExperience == null ? "null" : yearsOfExperience)
                    + ",\"skills\":[" + skillsJson + "]}";
        }
    }
}
