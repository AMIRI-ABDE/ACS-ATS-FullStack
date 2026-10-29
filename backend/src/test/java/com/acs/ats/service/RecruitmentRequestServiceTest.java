package com.acs.ats.service;

import com.acs.ats.entity.JobDescription;
import com.acs.ats.entity.RecruitmentRequest;
import com.acs.ats.entity.User;
import com.acs.ats.enums.*;
import com.acs.ats.exception.BadRequestException;
import com.acs.ats.exception.ResourceNotFoundException;
import com.acs.ats.repository.RecruitmentRequestRepository;
import com.acs.ats.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests du cycle de vie d'une demande de recrutement (EF-2.3).
 *
 * La règle sous test est la validité des transitions de statut :
 * en attente → en cours → clôturée, sans retour en arrière.
 */
@ExtendWith(MockitoExtension.class)
class RecruitmentRequestServiceTest {

    @Mock private RecruitmentRequestRepository requestRepo;
    @Mock private UserRepository userRepo;
    @Mock private NotificationService notificationService;

    @InjectMocks private RecruitmentRequestService service;

    private RecruitmentRequest requestWithStatus(RequestStatus status) {
        User requester = new User();
        requester.setId(1L);
        requester.setEmail("manager.cloud@acs.ma");
        requester.setFirstName("Youssef");
        requester.setLastName("Bennani");

        JobDescription jd = new JobDescription();
        jd.setTitle("Ingénieur Cloud");
        jd.setContractType(ContractType.CDI);
        jd.setSpecialty(Specialty.CLOUD);
        jd.setSeniorityLevel(SeniorityLevel.SENIOR);
        jd.setMinYearsExperience(3);
        jd.setNumberOfPositions(1);

        RecruitmentRequest rr = new RecruitmentRequest();
        rr.setId(5L);
        rr.setRequestedBy(requester);
        rr.setJobDescription(jd);
        rr.setStatus(status);
        rr.setDeadline(LocalDate.now().plusDays(30));
        rr.setPriority(Priority.HIGH);
        rr.setDepartment("Cloud");
        return rr;
    }

    private void givenRequest(RecruitmentRequest rr) {
        when(requestRepo.findById(5L)).thenReturn(Optional.of(rr));
        when(requestRepo.save(any(RecruitmentRequest.class))).thenAnswer(i -> i.getArgument(0));
    }

    // ---------- Transitions autorisées ----------

    @Test
    @DisplayName("Une demande en attente peut passer en cours de traitement")
    void allowsPendingToInProgress() {
        givenRequest(requestWithStatus(RequestStatus.PENDING));

        var result = service.updateStatus(5L, RequestStatus.IN_PROGRESS);

        assertThat(result.getStatus()).isEqualTo(RequestStatus.IN_PROGRESS);
    }

    @Test
    @DisplayName("Une demande en attente peut être clôturée directement")
    void allowsPendingToClosed() {
        givenRequest(requestWithStatus(RequestStatus.PENDING));

        var result = service.updateStatus(5L, RequestStatus.CLOSED);

        assertThat(result.getStatus()).isEqualTo(RequestStatus.CLOSED);
    }

    @Test
    @DisplayName("Une demande en cours peut être clôturée")
    void allowsInProgressToClosed() {
        givenRequest(requestWithStatus(RequestStatus.IN_PROGRESS));

        var result = service.updateStatus(5L, RequestStatus.CLOSED);

        assertThat(result.getStatus()).isEqualTo(RequestStatus.CLOSED);
    }

    // ---------- Transitions interdites ----------

    @Test
    @DisplayName("Une demande en cours ne peut pas revenir en attente")
    void forbidsInProgressBackToPending() {
        when(requestRepo.findById(5L)).thenReturn(
                Optional.of(requestWithStatus(RequestStatus.IN_PROGRESS)));

        assertThatThrownBy(() -> service.updateStatus(5L, RequestStatus.PENDING))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid status transition");

        verify(requestRepo, never()).save(any());
    }

    @Test
    @DisplayName("Une demande clôturée ne peut plus changer d'état")
    void forbidsAnyTransitionFromClosed() {
        when(requestRepo.findById(5L)).thenReturn(
                Optional.of(requestWithStatus(RequestStatus.CLOSED)));

        assertThatThrownBy(() -> service.updateStatus(5L, RequestStatus.IN_PROGRESS))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Une demande introuvable remonte une erreur explicite")
    void failsOnUnknownRequest() {
        when(requestRepo.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateStatus(404L, RequestStatus.CLOSED))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- Notification à la création (EF-2.4) ----------

    @Test
    @DisplayName("La création d'une demande notifie le département RH")
    void notifiesHrOnCreation() {
        User requester = new User();
        requester.setId(1L);
        requester.setEmail("manager.cloud@acs.ma");
        requester.setFirstName("Youssef");
        requester.setLastName("Bennani");

        when(userRepo.findByEmail("manager.cloud@acs.ma")).thenReturn(Optional.of(requester));
        when(requestRepo.save(any(RecruitmentRequest.class))).thenAnswer(i -> {
            RecruitmentRequest saved = i.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        var dto = new com.acs.ats.dto.request.RecruitmentRequestDto();
        var jdDto = new com.acs.ats.dto.request.JobDescriptionDto();
        jdDto.setTitle("Ingénieur Cloud");
        jdDto.setContractType(ContractType.CDI);
        jdDto.setSpecialty(Specialty.CLOUD);
        jdDto.setSeniorityLevel(SeniorityLevel.SENIOR);
        jdDto.setMinYearsExperience(3);
        jdDto.setNumberOfPositions(1);
        dto.setJobDescription(jdDto);
        dto.setDeadline(LocalDate.now().plusDays(30));
        dto.setPriority(Priority.HIGH);
        dto.setDepartment("Cloud");

        service.create(dto, "manager.cloud@acs.ma");

        verify(notificationService).notifyByRole(
                eq(Role.RH), eq(NotificationType.NEW_REQUEST), anyString(), eq(5L), eq("RecruitmentRequest"));
    }

    @Test
    @DisplayName("Une demande créée démarre au statut en attente")
    void newRequestStartsPending() {
        User requester = new User();
        requester.setId(1L);
        requester.setEmail("manager.cloud@acs.ma");
        requester.setFirstName("Youssef");
        requester.setLastName("Bennani");

        when(userRepo.findByEmail("manager.cloud@acs.ma")).thenReturn(Optional.of(requester));
        when(requestRepo.save(any(RecruitmentRequest.class))).thenAnswer(i -> {
            RecruitmentRequest saved = i.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        var dto = new com.acs.ats.dto.request.RecruitmentRequestDto();
        var jdDto = new com.acs.ats.dto.request.JobDescriptionDto();
        jdDto.setTitle("Ingénieur Cloud");
        jdDto.setContractType(ContractType.CDI);
        jdDto.setSpecialty(Specialty.CLOUD);
        jdDto.setSeniorityLevel(SeniorityLevel.SENIOR);
        jdDto.setMinYearsExperience(3);
        jdDto.setNumberOfPositions(1);
        dto.setJobDescription(jdDto);
        dto.setDeadline(LocalDate.now().plusDays(30));
        dto.setPriority(Priority.HIGH);
        dto.setDepartment("Cloud");

        var result = service.create(dto, "manager.cloud@acs.ma");

        assertThat(result.getStatus()).isEqualTo(RequestStatus.PENDING);
    }
}
