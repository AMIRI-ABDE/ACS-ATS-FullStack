package com.acs.ats.service;

import com.acs.ats.dto.response.CvResponse;
import com.acs.ats.entity.Candidate;
import com.acs.ats.entity.CurriculumVitae;
import com.acs.ats.repository.CvRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/**
 * Tests du classement par similarité TF-IDF (EF-1.4, SRS §5.1).
 *
 * Le dépôt et le service de conversion sont simulés : seul l'algorithme de
 * pondération et de classement est sous test.
 */
@ExtendWith(MockitoExtension.class)
class CvSemanticSearchServiceTest {

    @Mock
    private CvRepository cvRepository;

    @Mock
    private CvService cvService;

    @InjectMocks
    private CvSemanticSearchService searchService;

    private final Pageable firstPage = PageRequest.of(0, 20);

    @BeforeEach
    void stubConversion() {
        // La conversion en DTO n'est pas l'objet du test : on renvoie un DTO
        // portant l'identifiant, suffisant pour vérifier l'ordre du classement.
        //
        // lenient() est nécessaire : plusieurs tests (requête vide, corpus vide)
        // n'atteignent jamais la conversion. En mode strict — le défaut de
        // MockitoExtension — une stubbing non utilisée fait échouer le test.
        lenient().when(cvService.toResponse(any(CurriculumVitae.class))).thenAnswer(invocation -> {
            CurriculumVitae cv = invocation.getArgument(0);
            CvResponse response = new CvResponse();
            response.setId(cv.getId());
            return response;
        });
    }

    private CurriculumVitae cv(Long id, String rawText) {
        CurriculumVitae cv = new CurriculumVitae();
        cv.setId(id);
        cv.setRawText(rawText);
        cv.setCandidate(new Candidate());
        return cv;
    }

    @Test
    @DisplayName("Les CV les plus proches de la requête sont classés en tête")
    void ranksMostRelevantCvFirst() {
        when(cvRepository.findSearchableCorpus(any(), any(), any())).thenReturn(List.of(
                cv(1L, "Comptable, gestion de la paie et des déclarations fiscales."),
                cv(2L, "Développeur Java Spring Boot, architecture microservices Java."),
                cv(3L, "Technicien support, installation de postes de travail.")
        ));

        var results = searchService.search("développeur Java Spring", null, null, null, firstPage);

        assertThat(results.getContent()).isNotEmpty();
        assertThat(results.getContent().get(0).getCv().getId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Les CV sans aucun terme commun avec la requête sont exclus")
    void excludesCvWithoutAnyOverlap() {
        when(cvRepository.findSearchableCorpus(any(), any(), any())).thenReturn(List.of(
                cv(1L, "Développeur Java Spring Boot."),
                cv(2L, "Cuisinier, pâtisserie et service en salle.")
        ));

        var results = searchService.search("Java Spring", null, null, null, firstPage);

        assertThat(results.getContent())
                .extracting(r -> r.getCv().getId())
                .containsExactly(1L);
    }

    @Test
    @DisplayName("Le score est normalisé dans l'intervalle [0, 1]")
    void scoreStaysWithinUnitInterval() {
        when(cvRepository.findSearchableCorpus(any(), any(), any())).thenReturn(List.of(
                cv(1L, "Java Spring Boot Angular PostgreSQL"),
                cv(2L, "Java Spring")
        ));

        var results = searchService.search("Java Spring", null, null, null, firstPage);

        assertThat(results.getContent())
                .allSatisfy(r -> assertThat(r.getScore()).isBetween(0.0, 1.0));
    }

    @Test
    @DisplayName("Les résultats sont ordonnés par score décroissant")
    void resultsAreSortedByDescendingScore() {
        when(cvRepository.findSearchableCorpus(any(), any(), any())).thenReturn(List.of(
                cv(1L, "Angular TypeScript, un peu de Java."),
                cv(2L, "Java Java Java Spring Spring."),
                cv(3L, "Java Spring et Angular.")
        ));

        var results = searchService.search("Java Spring", null, null, null, firstPage);

        var scores = results.getContent().stream().map(r -> r.getScore()).toList();
        assertThat(scores).isSortedAccordingTo((a, b) -> Double.compare(b, a));
    }

    @Test
    @DisplayName("Une requête vide ne renvoie aucun résultat")
    void returnsEmptyForBlankQuery() {
        var results = searchService.search("   ", null, null, null, firstPage);

        assertThat(results.getContent()).isEmpty();
        assertThat(results.getTotalElements()).isZero();
    }

    @Test
    @DisplayName("Une requête nulle ne renvoie aucun résultat")
    void returnsEmptyForNullQuery() {
        var results = searchService.search(null, null, null, null, firstPage);

        assertThat(results.getContent()).isEmpty();
    }

    @Test
    @DisplayName("Un corpus vide ne renvoie aucun résultat")
    void returnsEmptyForEmptyCorpus() {
        when(cvRepository.findSearchableCorpus(any(), any(), any())).thenReturn(List.of());

        var results = searchService.search("Java", null, null, null, firstPage);

        assertThat(results.getContent()).isEmpty();
    }

    @Test
    @DisplayName("La pagination porte sur le classement complet, pas sur une tranche du corpus")
    void paginatesOverFullRanking() {
        when(cvRepository.findSearchableCorpus(any(), any(), any())).thenReturn(List.of(
                cv(1L, "Java Spring Boot microservices Java Spring"),
                cv(2L, "Java Spring Boot"),
                cv(3L, "Java uniquement")
        ));

        var page1 = searchService.search("Java Spring", null, null, null, PageRequest.of(0, 2));
        var page2 = searchService.search("Java Spring", null, null, null, PageRequest.of(1, 2));

        assertThat(page1.getContent()).hasSize(2);
        assertThat(page1.getTotalElements()).isEqualTo(3);
        assertThat(page2.getContent()).hasSize(1);
        // Le dernier élément de la page 2 doit être le moins pertinent du classement.
        assertThat(page2.getContent().get(0).getCv().getId()).isEqualTo(3L);
    }

    @Test
    @DisplayName("Une page au-delà du dernier résultat est vide mais conserve le total")
    void returnsEmptyPageBeyondLastResult() {
        when(cvRepository.findSearchableCorpus(any(), any(), any())).thenReturn(List.of(
                cv(1L, "Java Spring")
        ));

        var results = searchService.search("Java", null, null, null, PageRequest.of(5, 20));

        assertThat(results.getContent()).isEmpty();
        assertThat(results.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("Un CV sans texte extrait n'interrompt pas la recherche")
    void toleratesCvWithoutRawText() {
        when(cvRepository.findSearchableCorpus(any(), any(), any())).thenReturn(List.of(
                cv(1L, null),
                cv(2L, "Java Spring Boot")
        ));

        var results = searchService.search("Java", null, null, null, firstPage);

        assertThat(results.getContent())
                .extracting(r -> r.getCv().getId())
                .containsExactly(2L);
    }
}
