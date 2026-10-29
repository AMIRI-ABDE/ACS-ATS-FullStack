package com.acs.ats.dto.request;

import com.acs.ats.enums.Priority;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;

@Data
public class RecruitmentRequestDto {
    @NotNull @Valid
    private JobDescriptionDto jobDescription;
    @NotNull @FutureOrPresent
    private LocalDate deadline;
    @NotNull
    private Priority priority;
    @NotBlank
    private String department;
}
