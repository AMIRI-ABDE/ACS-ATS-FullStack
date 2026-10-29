package com.acs.ats.service;

import com.acs.ats.enums.Specialty;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de la classification heuristique des CV (EF-1.2, EF-1.3).
 *
 * CvClassifier est une classe sans dépendance Spring : elle se teste
 * directement, sans contexte applicatif ni base de données.
 */
class CvClassifierTest {

    private final CvClassifier classifier = new CvClassifier();

    // ---------- Spécialité (EF-1.2) ----------

    @Test
    @DisplayName("Un CV dominé par le vocabulaire cloud est classé CLOUD")
    void detectsCloudSpecialty() {
        String cv = "Ingénieur AWS et Azure, expert Kubernetes et Docker, "
                + "mise en place de pipelines DevOps avec Terraform.";

        var result = classifier.classify(cv);

        assertThat(result.specialty()).isEqualTo(Specialty.CLOUD);
    }

    @Test
    @DisplayName("Un CV dominé par le vocabulaire développement est classé DEVELOPMENT")
    void detectsDevelopmentSpecialty() {
        String cv = "Développeur Java Spring Boot, Angular et TypeScript. "
                + "Développement logiciel backend et frontend.";

        var result = classifier.classify(cv);

        assertThat(result.specialty()).isEqualTo(Specialty.DEVELOPMENT);
    }

    @Test
    @DisplayName("La spécialité retenue est celle dont les mots-clés dominent")
    void picksDominantSpecialtyWhenSeveralAppear() {
        // Vocabulaire réseau largement majoritaire, une seule mention cloud.
        String cv = "Administrateur réseau Cisco. Configuration routeur, switch, "
                + "firewall, VPN et TCP/IP. Certifié CCNA. Infrastructure réseau. "
                + "Notions de cloud.";

        var result = classifier.classify(cv);

        assertThat(result.specialty()).isEqualTo(Specialty.NETWORKS);
    }

    @Test
    @DisplayName("Un texte sans vocabulaire métier reconnu retombe sur OTHER")
    void fallsBackToOtherWhenNoKeywordMatches() {
        var result = classifier.classify("Curriculum vitae. Loisirs : natation, lecture.");

        assertThat(result.specialty()).isEqualTo(Specialty.OTHER);
    }

    @Test
    @DisplayName("Un texte nul est traité sans erreur")
    void handlesNullTextGracefully() {
        var result = classifier.classify(null);

        assertThat(result.specialty()).isEqualTo(Specialty.OTHER);
        assertThat(result.yearsOfExperience()).isNull();
        assertThat(result.skills()).isEmpty();
    }

    // ---------- Années d'expérience (EF-1.3) ----------

    @Test
    @DisplayName("L'expérience annoncée en toutes lettres est extraite")
    void extractsExperienceFromExplicitPhrase() {
        var result = classifier.classify("Ingénieur avec 7 ans d'expérience en développement.");

        assertThat(result.yearsOfExperience()).isEqualTo(7);
    }

    @Test
    @DisplayName("La formulation anglaise est reconnue")
    void extractsExperienceFromEnglishPhrase() {
        var result = classifier.classify("Software engineer with 5 years of experience.");

        assertThat(result.yearsOfExperience()).isEqualTo(5);
    }

    @Test
    @DisplayName("Entre plusieurs mentions, la plus élevée est retenue")
    void keepsHighestExplicitExperience() {
        var result = classifier.classify(
                "3 ans d'expérience en Java, 8 ans d'expérience en gestion de projet.");

        assertThat(result.yearsOfExperience()).isEqualTo(8);
    }

    @Test
    @DisplayName("À défaut de mention explicite, les périodes datées sont cumulées")
    void fallsBackToSummingDateRanges() {
        var result = classifier.classify(
                "Société A : 2015 - 2018. Société B : 2018 - 2022.");

        // (2018-2015) + (2022-2018) = 3 + 4
        assertThat(result.yearsOfExperience()).isEqualTo(7);
    }

    @Test
    @DisplayName("Une période en cours est bornée à l'année courante")
    void treatsOpenEndedRangeAsCurrentYear() {
        int startYear = java.time.Year.now().getValue() - 4;
        var result = classifier.classify("Poste actuel : " + startYear + " à présent.");

        assertThat(result.yearsOfExperience()).isEqualTo(4);
    }

    @Test
    @DisplayName("Une expérience non déterminable reste nulle plutôt que nulle-par-défaut")
    void returnsNullWhenExperienceCannotBeDetermined() {
        var result = classifier.classify("Développeur Java passionné, autodidacte.");

        assertThat(result.yearsOfExperience()).isNull();
    }

    @Test
    @DisplayName("Une durée aberrante est ignorée")
    void ignoresImplausibleExperienceValues() {
        var result = classifier.classify("99 ans d'expérience en informatique.");

        assertThat(result.yearsOfExperience()).isNull();
    }

    // ---------- Compétences ----------

    @Test
    @DisplayName("Les compétences détectées sont sans doublon")
    void extractsDistinctSkills() {
        var result = classifier.classify("Java, Spring, Java, Angular, Spring.");

        assertThat(result.skills()).doesNotHaveDuplicates();
        assertThat(result.skills()).contains("java", "spring", "angular");
    }

    // ---------- Sérialisation ----------

    @Test
    @DisplayName("Le résultat est sérialisable en JSON exploitable")
    void serializesResultToJson() {
        var result = classifier.classify("Développeur Java avec 4 ans d'expérience.");

        String json = result.toJson();

        assertThat(json).contains("\"specialty\":\"DEVELOPMENT\"");
        assertThat(json).contains("\"yearsOfExperience\":4");
        assertThat(json).contains("\"skills\":[");
    }

    @Test
    @DisplayName("Une expérience inconnue est sérialisée en null, pas en zéro")
    void serializesUnknownExperienceAsNull() {
        var result = classifier.classify("Développeur Java.");

        assertThat(result.toJson()).contains("\"yearsOfExperience\":null");
    }
}
