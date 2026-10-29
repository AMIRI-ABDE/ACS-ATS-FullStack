package com.acs.ats.dto.request;

import com.acs.ats.enums.SelectionStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Requête de décision RH sur un CV (EF-1.7).
 * Le statut ne peut être que SHORTLISTED, REJECTED ou RETAINED.
 * Le motif est obligatoire pour REJECTED (traçabilité RGPD).
 */
@Data
public class CvSelectionRequest {
    @NotNull
    private SelectionStatus status;
    private String motive;
}
