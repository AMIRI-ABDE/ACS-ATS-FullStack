package com.acs.ats.dto.response;

import com.acs.ats.enums.Priority;
import com.acs.ats.enums.RequestStatus;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class RecruitmentRequestResponse {
    private Long id;
    private String requestedByName;
    private String requestedByEmail;
    private JobDescriptionResponse jobDescription;
    private RequestStatus status;
    private LocalDate deadline;
    private Priority priority;
    private String department;
    private int cvCount;
    private boolean published;
    private LocalDateTime createdAt;
}
