package com.acs.ats.service;

import com.acs.ats.dto.request.JobDescriptionDto;
import com.acs.ats.dto.request.RecruitmentRequestDto;
import com.acs.ats.dto.response.JobDescriptionResponse;
import com.acs.ats.dto.response.RecruitmentRequestResponse;
import com.acs.ats.entity.JobDescription;
import com.acs.ats.entity.RecruitmentRequest;
import com.acs.ats.entity.User;
import com.acs.ats.enums.NotificationType;
import com.acs.ats.enums.RequestStatus;
import com.acs.ats.enums.Role;
import com.acs.ats.exception.BadRequestException;
import com.acs.ats.exception.ResourceNotFoundException;
import com.acs.ats.repository.RecruitmentRequestRepository;
import com.acs.ats.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Logique métier des demandes de recrutement (EF-2.1 à EF-2.4).
 */
@Service
@RequiredArgsConstructor
public class RecruitmentRequestService {

    private final RecruitmentRequestRepository requestRepo;
    private final UserRepository userRepo;
    private final NotificationService notificationService;

    @Transactional
    public RecruitmentRequestResponse create(RecruitmentRequestDto dto, String userEmail) {
        User user = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        JobDescription jd = mapJobDescription(dto.getJobDescription());

        RecruitmentRequest rr = RecruitmentRequest.builder()
                .requestedBy(user)
                .jobDescription(jd)
                .deadline(dto.getDeadline())
                .priority(dto.getPriority())
                .department(dto.getDepartment())
                .build();

        rr = requestRepo.save(rr);

        // EF-2.4 : notifier le département RH de la nouvelle demande
        notificationService.notifyByRole(Role.RH, NotificationType.NEW_REQUEST,
                "Nouvelle demande de recrutement : " + jd.getTitle() + " (" + dto.getDepartment() + ")",
                rr.getId(), "RecruitmentRequest");

        return toResponse(rr);
    }

    public Page<RecruitmentRequestResponse> findAll(Pageable pageable) {
        return requestRepo.findAllWithDetails(pageable).map(this::toResponse);
    }

    public Page<RecruitmentRequestResponse> findByStatus(RequestStatus status, Pageable pageable) {
        return requestRepo.findByStatus(status, pageable).map(this::toResponse);
    }

    public Page<RecruitmentRequestResponse> findByDepartment(String dept, Pageable pageable) {
        return requestRepo.findByDepartment(dept, pageable).map(this::toResponse);
    }

    public RecruitmentRequestResponse findById(Long id) {
        return toResponse(requestRepo.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("RecruitmentRequest", id)));
    }

    @Transactional
    public RecruitmentRequestResponse updateStatus(Long id, RequestStatus newStatus) {
        RecruitmentRequest rr = getOrThrow(id);

        // Validation de la transition de statut
        validateStatusTransition(rr.getStatus(), newStatus);
        rr.setStatus(newStatus);
        return toResponse(requestRepo.save(rr));
    }

    /** Détecte les demandes dont l'échéance est dépassée (EF-4.7). */
    public List<RecruitmentRequestResponse> findOverdue() {
        return requestRepo
                .findByStatusNotAndDeadlineBefore(RequestStatus.CLOSED, LocalDate.now())
                .stream().map(this::toResponse).toList();
    }

    // ---- Private helpers ----

    private RecruitmentRequest getOrThrow(Long id) {
        return requestRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RecruitmentRequest", id));
    }

    private void validateStatusTransition(RequestStatus from, RequestStatus to) {
        boolean valid = switch (from) {
            case PENDING -> to == RequestStatus.IN_PROGRESS || to == RequestStatus.CLOSED;
            case IN_PROGRESS -> to == RequestStatus.CLOSED;
            case CLOSED -> false;
        };
        if (!valid) {
            throw new BadRequestException(
                    "Invalid status transition: " + from + " → " + to);
        }
    }

    private JobDescription mapJobDescription(JobDescriptionDto dto) {
        return JobDescription.builder()
                .title(dto.getTitle())
                .contractType(dto.getContractType())
                .specialty(dto.getSpecialty())
                .seniorityLevel(dto.getSeniorityLevel())
                .minYearsExperience(dto.getMinYearsExperience())
                .technicalSkills(dto.getTechnicalSkills())
                .softSkills(dto.getSoftSkills())
                .numberOfPositions(dto.getNumberOfPositions())
                .description(dto.getDescription())
                .build();
    }

    private RecruitmentRequestResponse toResponse(RecruitmentRequest rr) {
        RecruitmentRequestResponse resp = new RecruitmentRequestResponse();
        resp.setId(rr.getId());
        resp.setRequestedByName(rr.getRequestedBy().getFirstName() + " " + rr.getRequestedBy().getLastName());
        resp.setRequestedByEmail(rr.getRequestedBy().getEmail());
        resp.setStatus(rr.getStatus());
        resp.setDeadline(rr.getDeadline());
        resp.setPriority(rr.getPriority());
        resp.setDepartment(rr.getDepartment());
        resp.setCvCount(rr.getCvList() != null ? rr.getCvList().size() : 0);
        resp.setCreatedAt(rr.getCreatedAt());
        resp.setPublished(rr.isPublished());

        JobDescription jd = rr.getJobDescription();
        JobDescriptionResponse jdr = new JobDescriptionResponse();
        jdr.setId(jd.getId());
        jdr.setTitle(jd.getTitle());
        jdr.setContractType(jd.getContractType());
        jdr.setSpecialty(jd.getSpecialty());
        jdr.setSeniorityLevel(jd.getSeniorityLevel());
        jdr.setMinYearsExperience(jd.getMinYearsExperience());
        jdr.setTechnicalSkills(jd.getTechnicalSkills());
        jdr.setSoftSkills(jd.getSoftSkills());
        jdr.setNumberOfPositions(jd.getNumberOfPositions());
        jdr.setDescription(jd.getDescription());
        resp.setJobDescription(jdr);

        return resp;
    }

    // ==================== PUBLICATION (Portail candidat) ====================

    @Transactional
    public RecruitmentRequestResponse publish(Long id) {
        RecruitmentRequest rr = getOrThrow(id);
        rr.setPublished(true);
        if (rr.getStatus() == RequestStatus.PENDING) {
            rr.setStatus(RequestStatus.IN_PROGRESS);
        }
        return toResponse(requestRepo.save(rr));
    }

    @Transactional(readOnly = true) // <-- AJOUT OBLIGATOIRE
    public Page<RecruitmentRequestResponse> findPublished(Pageable pageable) {
        return requestRepo.findByPublishedTrue(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true) // <-- AJOUT OBLIGATOIRE
    public RecruitmentRequestResponse findPublishedById(Long id) {
        RecruitmentRequest rr = requestRepo.findById(id)
                .filter(RecruitmentRequest::isPublished)
                .orElseThrow(() -> new ResourceNotFoundException("RecruitmentRequest", id));
        return toResponse(rr);
    }
    @Transactional
    public RecruitmentRequestResponse update(Long id, RecruitmentRequestDto dto) {
        RecruitmentRequest rr = getOrThrow(id);

        rr.setDeadline(dto.getDeadline());
        rr.setPriority(dto.getPriority());
        rr.setDepartment(dto.getDepartment());

        JobDescription jd = rr.getJobDescription();
        jd.setTitle(dto.getJobDescription().getTitle());
        jd.setContractType(dto.getJobDescription().getContractType());
        jd.setSpecialty(dto.getJobDescription().getSpecialty());
        jd.setSeniorityLevel(dto.getJobDescription().getSeniorityLevel());
        jd.setMinYearsExperience(dto.getJobDescription().getMinYearsExperience());
        jd.setTechnicalSkills(dto.getJobDescription().getTechnicalSkills());
        jd.setSoftSkills(dto.getJobDescription().getSoftSkills());
        jd.setNumberOfPositions(dto.getJobDescription().getNumberOfPositions());
        jd.setDescription(dto.getJobDescription().getDescription());

        return toResponse(requestRepo.save(rr));
    }
}
