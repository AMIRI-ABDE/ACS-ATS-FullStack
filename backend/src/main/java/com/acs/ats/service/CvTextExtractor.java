package com.acs.ats.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Extraction du texte brut d'un CV (PDF ou Word) — étape préalable du parsing
 * interne (EF-3.3).
 *
 * LIMITE CONNUE : seuls les formats PDF et DOCX sont supportés. Les PDF
 * scannés (image sans couche texte) ne produisent pas de texte exploitable
 * et aboutissent à une classification vide (spécialité OTHER, expérience
 * inconnue) plutôt qu'à une erreur bloquante — l'OCR est hors périmètre V1.
 */
@Component
@Slf4j
public class CvTextExtractor {

    /**
     * Extraction depuis un chemin — utilisé par le parsing des CV déjà rangés.
     */
    public String extractText(Path filePath, String originalFileName) {
        String extension = extension(originalFileName != null ? originalFileName : filePath.toString());

        try (InputStream in = Files.newInputStream(filePath)) {
            return extractByExtension(in, extension);
        } catch (IOException e) {
            throw new RuntimeException("Échec de l'extraction du texte pour " + originalFileName, e);
        }
    }

    /**
     * Extraction depuis un flux — utilisé par le classificateur de pièces
     * jointes email, où le fichier arrive en mémoire avant tout stockage.
     * Le flux n'est pas fermé par cette méthode : c'est à l'appelant, qui
     * l'a ouvert, de le fermer.
     */
    public String extractText(InputStream in, String originalFileName) {
        String extension = extension(originalFileName != null ? originalFileName : "");
        try {
            return extractByExtension(in, extension);
        } catch (IOException e) {
            throw new RuntimeException("Échec de l'extraction du texte pour " + originalFileName, e);
        }
    }

    private String extractByExtension(InputStream in, String extension) throws IOException {
        return switch (extension) {
            case "pdf" -> extractPdf(in);
            case "docx" -> extractDocx(in);
            default -> throw new IllegalArgumentException(
                    "Format non supporté par le parsing interne : " + extension);
        };
    }

    private String extractPdf(InputStream in) throws IOException {
        try (PDDocument doc = PDDocument.load(in)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    private String extractDocx(InputStream in) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(in);
             XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
            return extractor.getText();
        }
    }

    private String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot + 1).toLowerCase() : "";
    }
}
