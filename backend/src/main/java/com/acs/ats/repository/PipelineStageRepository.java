package com.acs.ats.repository;

import com.acs.ats.entity.PipelineStage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PipelineStageRepository extends JpaRepository<PipelineStage, Long> {
    List<PipelineStage> findByCandidateIdAndRecruitmentRequestIdOrderByEnteredAtAsc(Long candidateId, Long requestId);
    List<PipelineStage> findByRecruitmentRequestIdOrderByEnteredAtDesc(Long requestId);
}
