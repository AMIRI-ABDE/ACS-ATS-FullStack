package com.acs.ats.controller;

import com.acs.ats.dto.response.CvResponse;
import com.acs.ats.dto.response.RecruitmentRequestResponse;
import com.acs.ats.enums.CvSource;
import com.acs.ats.service.CvService;
import com.acs.ats.service.RecruitmentRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Endpoints publics — aucune authentification requise.
 *
 * Implémente le portail candidat décrit dans le cahier des charges §3.3
 * (point d'entrée unique, formulaire en ligne) et §3.4 (espace candidat
 * pour le dépôt direct de CV avec accusé de réception).
 *
 * Les offres ne sont visibles que si le chargé de recrutement les a
 * explicitement publiées (published = true). Le CV déposé via ce portail
 * est lié à la demande de recrutement correspondante et suit le même
 * pipeline de traitement que tout autre CV.
 */
@RestController
@RequestMapping("/api/public/jobs")
@RequiredArgsConstructor
public class PublicJobController {

    private final RecruitmentRequestService requestService;
    private final CvService cvService;

    /** Liste des offres publiées. */
    @GetMapping
    public ResponseEntity<Page<RecruitmentRequestResponse>> listPublished(
            @PageableDefault(size = 20) Pageable pageable) {
            return ResponseEntity.ok(requestService.findPublished(pageable));
    }

    /** Détail d'une offre publiée. */
    @GetMapping("/{id}")
    public ResponseEntity<RecruitmentRequestResponse> getJob(@PathVariable Long id) {
        return ResponseEntity.ok(requestService.findPublishedById(id));
    }

    /** Candidater à une offre (dépôt de CV). */
    @PostMapping(value = "/{id}/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CvResponse> apply(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "candidateEmail", required = false) String email,
            @RequestParam(value = "candidateFirstName", required = false) String firstName,
            @RequestParam(value = "candidateLastName", required = false) String lastName,
            @RequestParam(value = "candidatePhone", required = false) String phone) {

        // Vérifier que l'offre est bien publiée
        RecruitmentRequestResponse job = requestService.findPublishedById(id);

        // Utiliser le même service d'upload, lié à la demande
        CvResponse cv = cvService.upload(file, job.getDepartment(), id, email, firstName, lastName, phone, CvSource.CANDIDATE_PORTAL);

        return ResponseEntity.status(HttpStatus.CREATED).body(cv);
    }
}
