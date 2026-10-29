package com.acs.ats.dto.response;

import com.acs.ats.enums.ContractType;
import com.acs.ats.enums.SeniorityLevel;
import com.acs.ats.enums.Specialty;
import lombok.Data;

@Data
public class JobDescriptionResponse {
    private Long id;
    private String title;
    private ContractType contractType;
    private Specialty specialty;
    private SeniorityLevel seniorityLevel;
    private Integer minYearsExperience;
    private String technicalSkills;
    private String softSkills;
    private Integer numberOfPositions;
    private String description;
}
