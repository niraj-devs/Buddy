package com.buddy.development.controller;

import com.buddy.development.dto.AdminSkillEvidenceResponse;
import com.buddy.development.service.SkillEvidenceService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/development/evidence")
public class AdminSkillEvidenceController {

    private final SkillEvidenceService evidenceService;

    public AdminSkillEvidenceController(
            SkillEvidenceService evidenceService
    ) {
        this.evidenceService = evidenceService;
    }

    @GetMapping
    public List<AdminSkillEvidenceResponse> getEvidence(
            @RequestParam(required = false) String status
    ) {
        return evidenceService.getAdminEvidence(status);
    }

    @PatchMapping("/{evidenceId}/review")
    public AdminSkillEvidenceResponse reviewEvidence(
            @PathVariable Long evidenceId,
            @RequestBody Map<String, String> request,
            Authentication authentication
    ) {
        if (request == null || request.get("status") == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Review status is required"
            );
        }

        return evidenceService.reviewEvidence(
                evidenceId,
                authentication.getName(),
                request.get("status"),
                request.get("note")
        );
    }
}