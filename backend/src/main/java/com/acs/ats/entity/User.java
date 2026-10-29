package com.acs.ats.entity;

import com.acs.ats.enums.Role;
import jakarta.persistence.*;
import lombok.*;

/**
 * Utilisateur de la plateforme (EF-4.2).
 * Trois rôles : ADMIN, RH, MANAGER (département demandeur).
 */
@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class User extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private String department;

    @Builder.Default
    @Column(nullable = false)
    private boolean active = true;
}
