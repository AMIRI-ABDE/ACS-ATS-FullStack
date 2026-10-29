package com.acs.ats.controller;

import com.acs.ats.entity.EmailTemplate;
import com.acs.ats.repository.EmailTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/email-templates")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('RH', 'ADMIN')")
public class EmailController {

    private final EmailTemplateRepository templateRepo;

    @GetMapping
    public ResponseEntity<List<EmailTemplate>> listAll() {
        return ResponseEntity.ok(templateRepo.findAll());
    }

    @PostMapping("/{id}/preview")
    public ResponseEntity<Map<String, String>> preview(
            @PathVariable Long id,
            @RequestBody Map<String, String> variables) {
        EmailTemplate tpl = templateRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Template not found"));
        String subject = tpl.getSubject();
        String body = tpl.getBody();
        for (Map.Entry<String, String> e : variables.entrySet()) {
            subject = subject.replace("{{" + e.getKey() + "}}", e.getValue());
            body = body.replace("{{" + e.getKey() + "}}", e.getValue());
        }
        return ResponseEntity.ok(Map.of("subject", subject, "body", body));
    }
}