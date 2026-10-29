package com.acs.ats.email;

import com.acs.ats.enums.AttachmentType;
import com.acs.ats.enums.CvSource;
import com.acs.ats.service.CvService;
import jakarta.mail.Address;
import jakarta.mail.BodyPart;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Traite un message entrant : identifie l'expéditeur, extrait les pièces
 * jointes, les classe via {@link AttachmentClassifier}, et ingère les CV
 * par le point d'entrée unique {@code CvService.ingest} (EF-3.1).
 *
 * Résolution du département — cascade documentée en §3.3 du rapport :
 *  1. Sous-adressage : {@code local+cloud@gmail.com} ⇒ département "cloud".
 *     Gmail accepte n'importe quel tag après le "+" sans configuration.
 *  2. À défaut : département par défaut configuré ({@code ats.mail.default-department}),
 *     que la RH pourra réaffecter manuellement.
 *
 * Les pièces jointes classées {@code IGNORED} (logos, signatures) ne sont
 * pas ingérées. Les {@code COVER_LETTER} et {@code CERTIFICATE} ne sont
 * pas non plus ingérées comme CV — elles feront l'objet d'un rattachement
 * au dossier candidat en v5. Les {@code UNKNOWN} sont ingérées comme CV
 * pour ne perdre aucune candidature (voir raisonnement dans le classificateur).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class IncomingMailHandler {

    private static final Pattern SUBADDRESS = Pattern.compile("^([^+]+)\\+([^@]+)@");

    private final AttachmentClassifier classifier;
    private final CvService cvService;

    @Value("${ats.mail.default-department:NON_AFFECTE}")
    private String defaultDepartment;

    public void handle(MimeMessage message) {
        try {
            String subject = safeSubject(message);
            SenderIdentity sender = extractSender(message);
            String department = resolveDepartment(message);

            log.info("Email reçu : de={}, sujet=\"{}\", département={}",
                    sender.email, subject, department);

            Object content = message.getContent();
            if (!(content instanceof Multipart mp)) {
                log.info("Message sans pièce jointe — ignoré (corps texte seul)");
                return;
            }
            processParts(mp, sender, department);
        } catch (Exception e) {
            log.error("Échec du traitement d'un message entrant", e);
        }
    }

    private void processParts(Multipart mp, SenderIdentity sender, String department)
            throws MessagingException, IOException {
        for (int i = 0; i < mp.getCount(); i++) {
            BodyPart part = mp.getBodyPart(i);
            // Sous-multipart (message imbriqué, alternative HTML/texte) : récursion.
            if (part.getContent() instanceof Multipart nested) {
                processParts(nested, sender, department);
                continue;
            }
            if (part.getFileName() == null) {
                continue;
            }
            processAttachment(part, sender, department);
        }
    }

    private void processAttachment(BodyPart part, SenderIdentity sender, String department)
            throws MessagingException, IOException {
        String filename = part.getFileName();
        boolean inline = "inline".equalsIgnoreCase(part.getDisposition())
                || part.getHeader("Content-ID") != null;

        byte[] bytes;
        try (InputStream in = part.getInputStream()) {
            bytes = readAll(in);
        }

        AttachmentType type = classifier.classify(bytes, filename, inline);
        log.info("Pièce jointe {} classée {}", filename, type);

        // Seuls les documents pouvant être un CV entrent dans le référentiel
        // des candidatures. Les autres types sont journalisés — leur
        // rattachement au dossier candidat sera traité en v5.
        if (type != AttachmentType.CV && type != AttachmentType.UNKNOWN) {
            return;
        }

        cvService.ingest(bytes, filename, department, null,
                sender.email, sender.firstName, sender.lastName, null,
                CvSource.EMAIL);
    }

    // ---------- Extraction expéditeur et département ----------

    private SenderIdentity extractSender(MimeMessage message) throws MessagingException {
        Address[] from = message.getFrom();
        if (from == null || from.length == 0 || !(from[0] instanceof InternetAddress addr)) {
            return new SenderIdentity(null, null, null);
        }
        String email = addr.getAddress();
        String personal = addr.getPersonal();
        if (personal == null || personal.isBlank()) {
            return new SenderIdentity(email, null, null);
        }
        // Convention prénom nom, prénom en premier — courant en France et au Maroc.
        // Si le nom affiché est vide ou n'a qu'un mot, on ne devine pas : la RH complètera.
        String[] parts = personal.trim().split("\\s+", 2);
        String first = parts[0];
        String last = parts.length > 1 ? parts[1] : null;
        return new SenderIdentity(email, first, last);
    }

    private String resolveDepartment(MimeMessage message) throws MessagingException {
        Address[] recipients = message.getAllRecipients();
        if (recipients != null) {
            for (Address address : recipients) {
                if (address instanceof InternetAddress ia) {
                    Matcher m = SUBADDRESS.matcher(ia.getAddress());
                    if (m.find()) {
                        return m.group(2).toUpperCase();
                    }
                }
            }
        }
        return defaultDepartment;
    }

    private String safeSubject(MimeMessage message) {
        try {
            String s = message.getSubject();
            return s == null ? "(sans objet)" : s;
        } catch (MessagingException e) {
            return "(sujet illisible)";
        }
    }

    private byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) != -1) {
            out.write(buffer, 0, n);
        }
        return out.toByteArray();
    }

    private record SenderIdentity(String email, String firstName, String lastName) {}
}
