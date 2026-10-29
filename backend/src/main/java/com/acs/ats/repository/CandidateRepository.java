package com.acs.ats.repository;

import com.acs.ats.entity.Candidate;
import com.acs.ats.enums.SeniorityLevel;
import com.acs.ats.enums.Specialty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {
    Optional<Candidate> findByEmail(String email);

    @Query("SELECT c FROM Candidate c WHERE " +
           "(:specialty IS NULL OR c.specialty = :specialty) AND " +
           "(:seniority IS NULL OR c.seniorityLevel = :seniority) AND " +
           "(:keyword IS NULL OR LOWER(c.skills) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "   OR LOWER(c.firstName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "   OR LOWER(c.lastName) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<Candidate> search(
            @Param("specialty") Specialty specialty,
            @Param("seniority") SeniorityLevel seniority,
            @Param("keyword") String keyword,
            Pageable pageable);
}
