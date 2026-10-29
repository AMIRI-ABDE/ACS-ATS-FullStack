package com.acs.ats.service;

import com.acs.ats.dto.response.DashboardResponse;
import com.acs.ats.enums.CvProcessingStatus;
import com.acs.ats.enums.RequestStatus;
import com.acs.ats.enums.SelectionStatus;
import com.acs.ats.repository.CvRepository;
import com.acs.ats.repository.RecruitmentRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * KPIs du tableau de bord (EF-4.1).
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final CvRepository cvRepo;
    private final RecruitmentRequestRepository requestRepo;

    public DashboardResponse getStats() {
        DashboardResponse d = new DashboardResponse();
        d.setTotalCvReceived(cvRepo.count());
        d.setCvProcessed(cvRepo.countByProcessingStatus(CvProcessingStatus.PROCESSED));
        d.setCvPending(cvRepo.countByProcessingStatus(CvProcessingStatus.RECEIVED)
                + cvRepo.countByProcessingStatus(CvProcessingStatus.QUEUED_FOR_RETRY));
        d.setRequestsPending(requestRepo.countByStatus(RequestStatus.PENDING));
        d.setRequestsInProgress(requestRepo.countByStatus(RequestStatus.IN_PROGRESS));
        d.setRequestsClosed(requestRepo.countByStatus(RequestStatus.CLOSED));
        d.setOverdueRequests(requestRepo
                .findByStatusNotAndDeadlineBefore(RequestStatus.CLOSED, LocalDate.now()).size());
        d.setCandidatesRetained(cvRepo.countBySelectionStatus(SelectionStatus.RETAINED));
        return d;
    }
}
