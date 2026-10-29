package com.acs.ats.controller;

import com.acs.ats.dto.request.RecruitmentRequestDto;
import com.acs.ats.dto.response.RecruitmentRequestResponse;
import com.acs.ats.enums.RequestStatus;
import com.acs.ats.service.RecruitmentRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recruitment-requests")
@RequiredArgsConstructor
public class RecruitmentRequestController {

    private final RecruitmentRequestService service;

    /** Soumettre une demande (EF-2.1). Accessible aux MANAGER et RH. */
    @PostMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'ADMIN')")
    public ResponseEntity<RecruitmentRequestResponse> create(
            @Valid @RequestBody RecruitmentRequestDto dto,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(dto, auth.getName()));
    }

    @GetMapping
    public ResponseEntity<Page<RecruitmentRequestResponse>> findAll(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RecruitmentRequestResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<Page<RecruitmentRequestResponse>> findByStatus(
            @PathVariable RequestStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(service.findByStatus(status, pageable));
    }

    @GetMapping("/department/{dept}")
    public ResponseEntity<Page<RecruitmentRequestResponse>> findByDepartment(
            @PathVariable String dept,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(service.findByDepartment(dept, pageable));
    }

    /** Mettre à jour le statut (EF-2.3). RH et ADMIN uniquement. */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('RH', 'ADMIN')")
    public ResponseEntity<RecruitmentRequestResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam RequestStatus status) {
        return ResponseEntity.ok(service.updateStatus(id, status));
    }

    /** Publier une demande (portail candidat). */
    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('RH', 'ADMIN')")
    public ResponseEntity<RecruitmentRequestResponse> publish(@PathVariable Long id) {
        return ResponseEntity.ok(service.publish(id));
    }

    /** Demandes en retard (EF-4.7). */
    @GetMapping("/overdue")
    @PreAuthorize("hasAnyRole('RH', 'ADMIN')")
    public ResponseEntity<List<RecruitmentRequestResponse>> findOverdue() {
        return ResponseEntity.ok(service.findOverdue());
    }
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RH', 'ADMIN', 'MANAGER')")
    public ResponseEntity<RecruitmentRequestResponse> update(
            @PathVariable Long id,
            @RequestBody @Valid RecruitmentRequestDto dto) {
        return ResponseEntity.ok(service.update(id, dto));
    }
}