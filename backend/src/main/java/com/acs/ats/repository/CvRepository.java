package com.acs.ats.repository;

import com.acs.ats.entity.CurriculumVitae;
import com.acs.ats.enums.CvProcessingStatus;
import com.acs.ats.enums.SelectionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface CvRepository extends JpaRepository<CurriculumVitae, Long> {

    /** CVs en attente de retraitement IA (EF-3.4). */
    List<CurriculumVitae> findByProcessingStatusAndRetryCountLessThan(
            CvProcessingStatus status, int maxRetries);

    @Query("SELECT cv FROM CurriculumVitae cv " +
            "LEFT JOIN FETCH cv.candidate " +
            "LEFT JOIN FETCH cv.recruitmentRequest rr " +
            "LEFT JOIN FETCH rr.jobDescription " +
            "WHERE cv.id = :id")
    java.util.Optional<CurriculumVitae> findByIdWithCandidate(@Param("id") Long id);

    @Query("SELECT cv FROM CurriculumVitae cv LEFT JOIN FETCH cv.candidate c " +
            "LEFT JOIN FETCH cv.recruitmentRequest rr " +
            "LEFT JOIN FETCH rr.jobDescription " +
            "WHERE cv.rawText IS NOT NULL " +
            "AND (:department IS NULL OR cv.department = :department) " +
            "AND (:specialty IS NULL OR c.specialty = :specialty) " +
            "AND (:selectionStatus IS NULL OR cv.selectionStatus = :selectionStatus)")
    List<CurriculumVitae> findSearchableCorpus(
            @Param("department") String department,
            @Param("specialty") com.acs.ats.enums.Specialty specialty,
            @Param("selectionStatus") SelectionStatus selectionStatus);
    @Query(value = "SELECT cv FROM CurriculumVitae cv " +
            "LEFT JOIN FETCH cv.candidate c " +
            "LEFT JOIN FETCH cv.recruitmentRequest rr " +
            "LEFT JOIN FETCH rr.jobDescription " +
            "WHERE " +
            "(:status IS NULL OR cv.selectionStatus = :status) AND " +
            "(:processingStatus IS NULL OR cv.processingStatus = :processingStatus) AND " +
            "(:department IS NULL OR cv.department = :department) AND " +
            "(cast(:from as timestamp) IS NULL OR cv.receptionDate >= :from) AND " +
            "(cast(:to as timestamp) IS NULL OR cv.receptionDate <= :to) AND " +
            "(:specialty IS NULL OR c.specialty = :specialty)",
            countQuery = "SELECT count(cv) FROM CurriculumVitae cv LEFT JOIN cv.candidate c WHERE " +
                    "(:status IS NULL OR cv.selectionStatus = :status) AND " +
                    "(:processingStatus IS NULL OR cv.processingStatus = :processingStatus) AND " +
                    "(:department IS NULL OR cv.department = :department) AND " +
                    "(cast(:from as timestamp) IS NULL OR cv.receptionDate >= :from) AND " +
                    "(cast(:to as timestamp) IS NULL OR cv.receptionDate <= :to) AND " +
                    "(:specialty IS NULL OR c.specialty = :specialty)")
    Page<CurriculumVitae> search(
            @Param("status") SelectionStatus status,
            @Param("processingStatus") CvProcessingStatus processingStatus,
            @Param("department") String department,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("specialty") com.acs.ats.enums.Specialty specialty,
            Pageable pageable);

    long countByProcessingStatus(CvProcessingStatus status);
    long countBySelectionStatus(SelectionStatus status);
}