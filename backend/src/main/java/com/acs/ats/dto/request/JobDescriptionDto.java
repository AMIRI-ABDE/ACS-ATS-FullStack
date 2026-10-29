package com.acs.ats.dto.request;

import com.acs.ats.enums.ContractType;
import com.acs.ats.enums.SeniorityLevel;
import com.acs.ats.enums.Specialty;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class JobDescriptionDto {
    @NotBlank
    private String title;
    @NotNull
    private ContractType contractType;
    @NotNull
    private Specialty specialty;
    @NotNull
    private SeniorityLevel seniorityLevel;
    @NotNull @Min(0)
    private Integer minYearsExperience;
    private String technicalSkills;
    private String softSkills;
    @NotNull @Min(1)
    private Integer numberOfPositions;
    private String description;
}
