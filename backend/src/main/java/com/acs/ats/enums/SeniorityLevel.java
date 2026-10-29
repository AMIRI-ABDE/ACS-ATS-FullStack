package com.acs.ats.enums;

/**
 * Paliers de séniorité (EF-1.3).
 * Déduit par règle : JUNIOR < 1an, CONFIRMED < 3ans, SENIOR < 7ans, EXPERT ≥ 7ans.
 */
public enum SeniorityLevel {
    JUNIOR,
    CONFIRMED,
    SENIOR,
    EXPERT
}
