package com.acs.ats.repository;

import com.acs.ats.entity.RecruitmentRequest;
import com.acs.ats.enums.RequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface RecruitmentRequestRepository extends JpaRepository<RecruitmentRequest, Long> {
    Page<RecruitmentRequest> findByStatus(RequestStatus status, Pageable pageable);
    Page<RecruitmentRequest> findByDepartment(String department, Pageable pageable);

    /** Demandes en retard (EF-4.7). */
    List<RecruitmentRequest> findByStatusNotAndDeadlineBefore(RequestStatus excludedStatus, LocalDate date);
    @Query("SELECT rr FROM RecruitmentRequest rr " +
            "LEFT JOIN FETCH rr.jobDescription " +
            "LEFT JOIN FETCH rr.requestedBy " +
            "LEFT JOIN FETCH rr.cvList " +
            "WHERE rr.id = :id")
    java.util.Optional<RecruitmentRequest> findByIdWithDetails(@Param("id") Long id);
    @Query(value = "SELECT rr FROM RecruitmentRequest rr " +
            "LEFT JOIN FETCH rr.jobDescription " +
            "LEFT JOIN FETCH rr.requestedBy " +
            "LEFT JOIN FETCH rr.cvList",
            countQuery = "SELECT count(rr) FROM RecruitmentRequest rr")
    Page<RecruitmentRequest> findAllWithDetails(Pageable pageable);
    long countByStatus(RequestStatus status);

    Page<RecruitmentRequest> findByPublishedTrue(Pageable pageable);
}
