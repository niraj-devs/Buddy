package com.buddy.opportunity.controller;

import com.buddy.opportunity.dto.OpportunityCreateRequest;
import com.buddy.opportunity.dto.OpportunityResponse;
import com.buddy.opportunity.dto.OpportunitySkillAssignmentRequest;
import com.buddy.opportunity.dto.OpportunitySkillResponse;
import com.buddy.opportunity.service.AdminOpportunityService;
import com.buddy.opportunity.service.OpportunitySkillService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.util.List;

@RestController
@RequestMapping("/api/admin/opportunities")
public class AdminOpportunityController {

    private final AdminOpportunityService adminOpportunityService;
    private final OpportunitySkillService opportunitySkillService;

    public AdminOpportunityController(
            AdminOpportunityService adminOpportunityService,
            OpportunitySkillService opportunitySkillService
    ) {
        this.adminOpportunityService = adminOpportunityService;
        this.opportunitySkillService = opportunitySkillService;
    }

    @GetMapping
    public Page<OpportunityResponse> getAllOpportunities(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        Sort sort = Sort.by(
                Sort.Order.desc("createdAt"),
                Sort.Order.desc("id")
        );

        return adminOpportunityService.getAllOpportunities(
                search,
                PageRequest.of(safePage, safeSize, sort)
        );
    }

    @PatchMapping("/{opportunityId}/status")
    public OpportunityResponse updateOpportunityStatus(
            @PathVariable Long opportunityId,
            @RequestParam boolean active
    ) {
        return adminOpportunityService.updateOpportunityStatus(
                opportunityId,
                active
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OpportunityResponse createOpportunity(
            @Valid @RequestBody OpportunityCreateRequest request
    ) {
        return adminOpportunityService.createOpportunity(request);
    }

    @PutMapping("/{opportunityId}")
    public OpportunityResponse updateOpportunity(
            @PathVariable Long opportunityId,
            @Valid @RequestBody OpportunityCreateRequest request
    ) {
        return adminOpportunityService.updateOpportunity(
                opportunityId,
                request
        );
    }

    @GetMapping("/{opportunityId}/skills")
    public List<OpportunitySkillResponse> getOpportunitySkills(
            @PathVariable Long opportunityId
    ) {
        return opportunitySkillService.getSkills(opportunityId);
    }
    @PutMapping("/{opportunityId}/skills")
    public List<OpportunitySkillResponse> replaceOpportunitySkills(
            @PathVariable Long opportunityId,
            @Valid @RequestBody OpportunitySkillAssignmentRequest request
    ) {
        return opportunitySkillService.replaceSkills(opportunityId, request);
    }
}
