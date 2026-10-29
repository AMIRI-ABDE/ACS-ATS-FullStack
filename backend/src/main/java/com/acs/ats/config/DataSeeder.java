package com.acs.ats.config;

import com.acs.ats.entity.EmailTemplate;
import com.acs.ats.entity.User;
import com.acs.ats.enums.EmailTemplateType;
import com.acs.ats.enums.Role;
import com.acs.ats.repository.EmailTemplateRepository;
import com.acs.ats.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seed data pour l'environnement dev.
 * Crée les utilisateurs de test et les templates email par défaut.
 */
@Component
@Profile("dev")
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepo;
    private final EmailTemplateRepository emailTemplateRepo;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedUsers();
        seedEmailTemplates();
    }

    private void seedUsers() {
        if (userRepo.count() > 0) return;

        userRepo.save(User.builder()
                .email("admin@acs.ma")
                .password(passwordEncoder.encode("admin123"))
                .firstName("Admin").lastName("System")
                .role(Role.ADMIN).department("IT").build());

        userRepo.save(User.builder()
                .email("rh@acs.ma")
                .password(passwordEncoder.encode("rh123456"))
                .firstName("Fatima").lastName("El Amrani")
                .role(Role.RH).department("Ressources Humaines").build());

        userRepo.save(User.builder()
                .email("manager.cloud@acs.ma")
                .password(passwordEncoder.encode("cloud123"))
                .firstName("Youssef").lastName("Bennani")
                .role(Role.MANAGER).department("Cloud").build());

        userRepo.save(User.builder()
                .email("manager.data@acs.ma")
                .password(passwordEncoder.encode("data1234"))
                .firstName("Sara").lastName("Tazi")
                .role(Role.MANAGER).department("Data & IA").build());

        log.info("Seed users created: admin@acs.ma, rh@acs.ma, manager.cloud@acs.ma, manager.data@acs.ma");
    }

    private void seedEmailTemplates() {
        if (emailTemplateRepo.count() > 0) return;

        emailTemplateRepo.save(EmailTemplate.builder()
                .type(EmailTemplateType.ACKNOWLEDGMENT)
                .subject("Accusé de réception de votre candidature — Atlas Cloud Services")
                .body("Bonjour {{candidateName}},\n\nNous accusons réception de votre candidature pour le poste de {{jobTitle}}. Votre dossier sera examiné dans les meilleurs délais.\n\nCordialement,\nDépartement RH — Atlas Cloud Services")
                .build());

        emailTemplateRepo.save(EmailTemplate.builder()
                .type(EmailTemplateType.PRESELECTION_REJECTION)
                .subject("Suite à votre candidature — Atlas Cloud Services")
                .body("Bonjour {{candidateName}},\n\nAprès examen de votre candidature pour le poste de {{jobTitle}}, nous ne sommes pas en mesure de donner une suite favorable à votre dossier dans le cadre de cette offre.\n\nNous vous souhaitons plein succès dans vos recherches.\n\nCordialement,\nDépartement RH — Atlas Cloud Services")
                .build());

        emailTemplateRepo.save(EmailTemplate.builder()
                .type(EmailTemplateType.INTERVIEW_INVITATION)
                .subject("Convocation à un entretien — Atlas Cloud Services")
                .body("Bonjour {{candidateName}},\n\nNous avons le plaisir de vous convier à un entretien pour le poste de {{jobTitle}}.\n\nDate proposée : {{interviewDate}}\nHeure : {{interviewTime}}\nLieu / Lien : {{interviewLocation}}\n\nMerci de confirmer votre disponibilité.\n\nCordialement,\nDépartement RH — Atlas Cloud Services")
                .build());

        emailTemplateRepo.save(EmailTemplate.builder()
                .type(EmailTemplateType.POST_INTERVIEW_REJECTION)
                .subject("Suite à votre entretien — Atlas Cloud Services")
                .body("Bonjour {{candidateName}},\n\nSuite à l'entretien que nous avons eu le plaisir de mener avec vous pour le poste de {{jobTitle}}, nous ne sommes pas en mesure de retenir votre candidature.\n\nNous vous remercions pour le temps consacré et vous souhaitons bonne continuation.\n\nCordialement,\nDépartement RH — Atlas Cloud Services")
                .build());

        emailTemplateRepo.save(EmailTemplate.builder()
                .type(EmailTemplateType.SELECTION_CONFIRMATION)
                .subject("Votre candidature a été retenue — Atlas Cloud Services")
                .body("Bonjour {{candidateName}},\n\nNous avons le plaisir de vous informer que votre candidature pour le poste de {{jobTitle}} a été retenue.\n\nNous reviendrons vers vous prochainement avec les détails relatifs à la suite du processus.\n\nCordialement,\nDépartement RH — Atlas Cloud Services")
                .build());

        log.info("Seed email templates created (5 types)");
    }
}
