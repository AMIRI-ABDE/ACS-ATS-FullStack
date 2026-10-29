package com.acs.ats.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.integration.dsl.Pollers;
import org.springframework.integration.mail.dsl.Mail;

import jakarta.mail.internet.MimeMessage;
import java.util.Properties;

/**
 * Connecteur email entrant (EF-3.1, canal EMAIL).
 *
 * Se connecte à la boîte de captation (par défaut Gmail via IMAPS) et
 * scrute périodiquement les messages non lus. Chaque message est transformé
 * en un ou plusieurs CV par {@link IncomingMailHandler}.
 *
 * Activation contrôlée par {@code ats.mail.enabled}. À FALSE par défaut :
 * le connecteur ne démarre pas sans configuration explicite, ce qui évite
 * qu'un environnement de développement fraîchement cloné tente une
 * connexion IMAP et échoue au démarrage.
 *
 * Authentification :
 * <ul>
 *   <li>Gmail personnel — mot de passe d'application (2FA obligatoire),
 *       fonctionne tel quel.</li>
 *   <li>Gmail Workspace / compte pro — depuis mai 2025, seul OAuth 2.0 est
 *       accepté. Un renouvellement des identifiants sera nécessaire au
 *       moment du passage en production ACS.</li>
 * </ul>
 *
 * Sous-adressage : Gmail supporte {@code local+tag@gmail.com} sans
 * configuration. Le tag est extrait par {@link IncomingMailHandler} pour
 * router le CV vers le bon département. Voir la documentation du module
 * email pour la convention retenue.
 */
@Configuration
@ConditionalOnProperty(name = "ats.mail.enabled", havingValue = "true")
@Slf4j
public class MailInboundConfig {

    @Value("${ats.mail.host}")           private String host;
    @Value("${ats.mail.port:993}")       private int port;
    @Value("${ats.mail.username}")       private String username;
    @Value("${ats.mail.password}")       private String password;
    @Value("${ats.mail.folder:INBOX}")   private String folder;
    @Value("${ats.mail.poll-ms:60000}")  private long pollMs;

    @Bean
    public Properties javaMailProperties() {
        Properties props = new Properties();
        props.put("mail.imap.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
        props.put("mail.imap.socketFactory.fallback", "false");
        props.put("mail.store.protocol", "imaps");
        props.put("mail.debug", "false");
        return props;
    }

    /**
     * Construit l'URL de connexion IMAP en encodant les identifiants — un
     * caractère spécial dans le mot de passe (ex. {@code @} ou {@code /})
     * casserait le parsing d'URL sinon.
     */
    private String storeUri() {
        String user = java.net.URLEncoder.encode(username, java.nio.charset.StandardCharsets.UTF_8);
        String pass = java.net.URLEncoder.encode(password, java.nio.charset.StandardCharsets.UTF_8);
        return "imaps://" + user + ":" + pass + "@" + host + ":" + port + "/" + folder;
    }

    @Bean
    public IntegrationFlow imapMailInboundFlow(IncomingMailHandler handler,
                                               Properties javaMailProperties) {
        log.info("Connecteur email actif : {} @ {}:{} (scrutation toutes les {} ms)",
                username, host, port, pollMs);
        return IntegrationFlow
                .from(Mail.imapInboundAdapter(storeUri())
                                .shouldMarkMessagesAsRead(true)
                                .shouldDeleteMessages(false)
                                .javaMailProperties(javaMailProperties)
                                .simpleContent(true)
                                .maxFetchSize(10),
                        e -> e.autoStartup(true).poller(Pollers.fixedDelay(pollMs)))
                .handle(MimeMessage.class, (message, headers) -> {
                    handler.handle(message);
                    return null;
                })
                .get();
    }
}
