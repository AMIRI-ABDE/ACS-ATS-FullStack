package com.acs.ats.dto.response;

import com.acs.ats.enums.CvProcessingStatus;
import com.acs.ats.enums.SelectionStatus;
import com.acs.ats.enums.SeniorityLevel;
import com.acs.ats.enums.Specialty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CvResponse {
    private Long id;
    private Long candidateId;
    private String candidateName;
    private String originalFileName;
    private LocalDateTime receptionDate;
    private CvProcessingStatus processingStatus;
    private SelectionStatus selectionStatus;
    private String selectionMotive;
    private String department;
    private Specialty candidateSpecialty;
    private SeniorityLevel candidateSeniority;
    private Integer yearsOfExperience;
    private String skills;
    private Long recruitmentRequestId;
    private LocalDateTime createdAt;
    private String source;
    private String candidateEmail;
    private String recruitmentRequestTitle;
}
