package com.acs.ats.service;

import com.acs.ats.dto.response.CvSimilarityResult;
import com.acs.ats.entity.CurriculumVitae;
import com.acs.ats.enums.SelectionStatus;
import com.acs.ats.enums.Specialty;
import com.acs.ats.repository.CvRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Recherche par similarité textuelle (TF-IDF + cosinus), calculée en mémoire
 * à la demande — palier intermédiaire avant le service de recherche isolé
 * pgvector/FAISS décrit au SRS §5.1/§5.2 (US-15, phase d'extension).
 *
 * Choix délibéré : le SRS cite lui-même le TF-IDF comme "base de comparaison
 * mesurable" (bibliographie [2], [5]) avant de recommander les embeddings
 * sémantiques. Cette implémentation en constitue une version fonctionnelle,
 * strictement additive au backend existant (aucun endpoint ni service
 * existant modifié).
 *
 * LIMITE CONNUE (documentée au rapport) : le corpus est reconstruit et
 * pondéré en mémoire à chaque requête — coût qui croît avec le volume de CV,
 * exactement la limite que le SRS §2.7 attribue aux approches sans index
 * dédié. Acceptable au périmètre du MVP ; c'est précisément ce que le futur
 * index pgvector/FAISS est destiné à résoudre à plus grande échelle.
 */
@Service
@RequiredArgsConstructor
public class CvSemanticSearchService {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("[a-zàâäéèêëïîôöùûüç0-9+#.]+");

    private static final Set<String> STOPWORDS = Set.of(
            "le", "la", "les", "de", "des", "du", "un", "une", "et", "en", "dans", "pour",
            "avec", "sur", "au", "aux", "ce", "cette", "ces", "est", "sont", "que", "qui",
            "the", "and", "for", "with", "of", "in", "to", "a", "an", "on", "is", "are",
            "as", "at", "by", "from", "or", "we", "our", "years", "year", "ans", "année", "années"
    );

    private final CvRepository cvRepository;
    private final CvService cvService;

    /**
     * Classe les CV du corpus par pertinence décroissante vis-à-vis de la
     * requête, puis renvoie la tranche demandée.
     *
     * La pagination est appliquée APRÈS le calcul des scores, et non avant :
     * le classement porte sur l'ensemble du corpus filtré, sans quoi la
     * deuxième page ne contiendrait pas les résultats réellement classés 21e
     * à 40e. Le tri intrinsèque du Pageable est donc ignoré — l'ordre est
     * imposé par le score de similarité.
     */
    public Page<CvSimilarityResult> search(String query, Specialty specialty,
                                           String department, SelectionStatus selectionStatus,
                                           Pageable pageable) {
        List<CurriculumVitae> corpus = cvRepository.findSearchableCorpus(department, specialty, selectionStatus);
        if (corpus.isEmpty() || query == null || query.isBlank()) {
            return Page.empty(pageable);
        }

        List<List<String>> docTokens = corpus.stream()
                .map(cv -> tokenize(cv.getRawText()))
                .toList();

        Map<String, Double> idf = computeIdf(docTokens);

        List<Map<String, Double>> docVectors = docTokens.stream()
                .map(tokens -> normalize(tfIdfVector(tokens, idf)))
                .toList();

        Map<String, Double> queryVector = normalize(tfIdfVector(tokenize(query), idf));

        List<CvSimilarityResult> results = new ArrayList<>();
        for (int i = 0; i < corpus.size(); i++) {
            double score = cosineSimilarity(queryVector, docVectors.get(i));
            if (score > 0) {
                results.add(new CvSimilarityResult(cvService.toResponse(corpus.get(i)), score));
            }
        }

        results.sort((a, b) -> Double.compare(b.getScore(), a.getScore()));

        int total = results.size();
        int start = (int) pageable.getOffset();
        if (start >= total) {
            return new PageImpl<>(List.of(), pageable, total);
        }
        int end = Math.min(start + pageable.getPageSize(), total);
        return new PageImpl<>(results.subList(start, end), pageable, total);
    }

    private List<String> tokenize(String text) {
        if (text == null) return List.of();
        var matcher = TOKEN_PATTERN.matcher(text.toLowerCase());
        List<String> tokens = new ArrayList<>();
        while (matcher.find()) {
            String tok = matcher.group();
            if (tok.length() > 2 && !STOPWORDS.contains(tok)) {
                tokens.add(tok);
            }
        }
        return tokens;
    }

    private Map<String, Double> computeIdf(List<List<String>> docTokens) {
        int n = docTokens.size();
        Map<String, Integer> docFrequency = new HashMap<>();
        for (List<String> tokens : docTokens) {
            for (String term : new HashSet<>(tokens)) {
                docFrequency.merge(term, 1, Integer::sum);
            }
        }
        Map<String, Double> idf = new HashMap<>();
        for (var entry : docFrequency.entrySet()) {
            // Formule lissée (sklearn-style) : évite log(0) et une IDF négative.
            idf.put(entry.getKey(), Math.log((double) (n + 1) / (entry.getValue() + 1)) + 1.0);
        }
        return idf;
    }

    private Map<String, Double> tfIdfVector(List<String> tokens, Map<String, Double> idf) {
        if (tokens.isEmpty()) return Map.of();
        Map<String, Long> termFreq = tokens.stream()
                .collect(Collectors.groupingBy(t -> t, Collectors.counting()));
        Map<String, Double> vector = new HashMap<>();
        for (var entry : termFreq.entrySet()) {
            double tf = entry.getValue();
            // Termes absents du corpus (ex. faute de frappe côté requête) : IDF par défaut neutre.
            double termIdf = idf.getOrDefault(entry.getKey(), 1.0);
            vector.put(entry.getKey(), tf * termIdf);
        }
        return vector;
    }

    private Map<String, Double> normalize(Map<String, Double> vector) {
        double norm = Math.sqrt(vector.values().stream().mapToDouble(v -> v * v).sum());
        if (norm == 0) return vector;
        Map<String, Double> normalized = new HashMap<>();
        for (var entry : vector.entrySet()) {
            normalized.put(entry.getKey(), entry.getValue() / norm);
        }
        return normalized;
    }

    private double cosineSimilarity(Map<String, Double> a, Map<String, Double> b) {
        double dot = 0;
        // Les deux vecteurs sont déjà normalisés (norme 1) : le produit scalaire est le cosinus.
        Map<String, Double> smaller = a.size() < b.size() ? a : b;
        Map<String, Double> larger = a.size() < b.size() ? b : a;
        for (var entry : smaller.entrySet()) {
            Double other = larger.get(entry.getKey());
            if (other != null) {
                dot += entry.getValue() * other;
            }
        }
        return dot;
    }
}
