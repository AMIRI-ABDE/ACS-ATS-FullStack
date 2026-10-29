package com.acs.ats.controller;

import com.acs.ats.dto.request.CvSelectionRequest;
import com.acs.ats.dto.response.CvResponse;
import com.acs.ats.dto.response.CvSimilarityResult;
import com.acs.ats.enums.CvProcessingStatus;
import com.acs.ats.enums.SelectionStatus;
import com.acs.ats.enums.Specialty;
import com.acs.ats.service.CvSemanticSearchService;
import com.acs.ats.service.CvService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/cvs")
@RequiredArgsConstructor
public class CvController {

    private final CvService cvService;
    private final CvSemanticSearchService cvSemanticSearchService;

    /** Upload d'un CV (EF-3.1). */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CvResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("department") String department,
            @RequestParam(value = "recruitmentRequestId", required = false) Long requestId,
            @RequestParam(value = "candidateEmail", required = false) String email,
            @RequestParam(value = "candidateFirstName", required = false) String firstName,
            @RequestParam(value = "candidateLastName", required = false) String lastName,
            @RequestParam(value = "candidatePhone", required = false) String phone) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cvService.upload(file, department, requestId, email, firstName, lastName, phone));
    }

    /** Recherche multicritère paginée (EF-1.4). */
    @GetMapping
    public ResponseEntity<Page<CvResponse>> search(
            @RequestParam(required = false) SelectionStatus selectionStatus,
            @RequestParam(required = false) CvProcessingStatus processingStatus,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Specialty specialty,
            @PageableDefault(size = 20) Pageable pageable) {

        return ResponseEntity.ok(cvService.search(selectionStatus, processingStatus,
                department, from, to, specialty, pageable));
    }

    /**
     * Recherche par similarité textuelle TF-IDF (SRS §5.1).
     *
     * Endpoint distinct de la recherche par filtres stricts ci-dessus : il
     * classe les CV par pertinence décroissante vis-à-vis d'une requête en
     * langage libre (ex. les compétences d'une fiche de poste), au lieu de
     * ne renvoyer que les correspondances exactes. Les filtres structurés
     * restent applicables pour restreindre le corpus avant pondération.
     *
     * Constitue la base de comparaison mesurable que le SRS impose avant
     * généralisation de la recherche sémantique vectorielle (US-15).
     */
    @GetMapping("/search/similar")
    public ResponseEntity<Page<CvSimilarityResult>> searchSimilar(
            @RequestParam String query,
            @RequestParam(required = false) Specialty specialty,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) SelectionStatus selectionStatus,
            @PageableDefault(size = 20) Pageable pageable) {

        return ResponseEntity.ok(cvSemanticSearchService.search(
                query, specialty, department, selectionStatus, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CvResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(cvService.findById(id));
    }

    /** Télécharge le fichier CV original en gardant son nom lisible. */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        CvResponse cv = cvService.findById(id);
        Resource resource = cvService.loadCvFile(id);
        String downloadName = cv.getOriginalFileName() != null
                ? cv.getOriginalFileName()
                : resource.getFilename();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + downloadName + "\"")
                .body(resource);
    }

    /** Signaler les écarts automatiquement (EF-1.6). */
    @PostMapping("/{id}/flag")
    @PreAuthorize("hasAnyRole('RH', 'ADMIN')")
    public ResponseEntity<CvResponse> flag(
            @PathVariable Long id,
            @RequestParam Long recruitmentRequestId) {
        return ResponseEntity.ok(cvService.flagIfMismatch(id, recruitmentRequestId));
    }

    /** Décision humaine sur un CV (EF-1.7). RH uniquement. */
    @PatchMapping("/{id}/decide")
    @PreAuthorize("hasAnyRole('RH', 'ADMIN')")
    public ResponseEntity<CvResponse> decide(
            @PathVariable Long id,
            @Valid @RequestBody CvSelectionRequest req,
            Authentication auth) {
        return ResponseEntity.ok(cvService.decide(id, req, auth.getName()));
    }
}
