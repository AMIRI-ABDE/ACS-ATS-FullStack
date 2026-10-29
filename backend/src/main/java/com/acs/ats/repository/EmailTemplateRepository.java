package com.acs.ats.repository;

import com.acs.ats.entity.EmailTemplate;
import com.acs.ats.enums.EmailTemplateType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmailTemplateRepository extends JpaRepository<EmailTemplate, Long> {
    Optional<EmailTemplate> findByType(EmailTemplateType type);
}
