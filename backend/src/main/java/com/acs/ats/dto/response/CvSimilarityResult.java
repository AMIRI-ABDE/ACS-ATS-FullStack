package com.acs.ats.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Résultat de la recherche par similarité textuelle (V2, TF-IDF).
 * score dans [0, 1] — 1 signifie un recouvrement lexical parfait avec la requête.
 */
@Data
@AllArgsConstructor
public class CvSimilarityResult {
    private CvResponse cv;
    private double score;
}
