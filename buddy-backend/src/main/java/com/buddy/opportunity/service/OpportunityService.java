package com.buddy.opportunity.service;

import com.buddy.opportunity.dto.OpportunityResponse;
import com.buddy.opportunity.dto.OpportunitySummaryResponse;
import com.buddy.opportunity.entity.Opportunity;
import com.buddy.opportunity.repository.OpportunityRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Collection;

@Service
public class OpportunityService {

    private final OpportunityRepository opportunityRepository;

    public OpportunityService(
            OpportunityRepository opportunityRepository
    ) {
        this.opportunityRepository = opportunityRepository;
    }

    @Transactional(readOnly = true)
    public List<OpportunityResponse> getActiveOpportunities() {
        return opportunityRepository.findByActiveTrue()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OpportunityResponse> getActiveOpportunitiesByType(
            String opportunityType
    ) {
        String normalizedType = opportunityType.trim().toUpperCase();

        return opportunityRepository
                .findByOpportunityTypeAndActiveTrue(normalizedType)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OpportunityResponse> searchActiveOpportunities(
            String type,
            String location,
            String workMode,
            LocalDateTime deadlineFrom,
            LocalDateTime deadlineTo,
            Long skillId
    ) {
        String normalizedType = normalize(type);
        String normalizedLocation = normalize(location);
        String normalizedWorkMode = normalize(workMode);

        if (normalizedType != null && !List.of(
                "INTERNSHIP", "JOB", "HACKATHON",
                "SCHOLARSHIP", "COMPETITION", "OTHER"
        ).contains(normalizedType)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid opportunity type"
            );
        }

        if (normalizedWorkMode != null && !List.of(
                "REMOTE", "HYBRID", "ONSITE"
        ).contains(normalizedWorkMode)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid work mode"
            );
        }

        if (deadlineFrom != null && deadlineTo != null
                && deadlineFrom.isAfter(deadlineTo)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Deadline start must not be after deadline end"
            );
        }

        if (skillId != null && skillId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Skill ID must be positive"
            );
        }

        return opportunityRepository.searchActiveOpportunities(
                        normalizedType,
                        normalizedLocation,
                        normalizedWorkMode,
                        deadlineFrom,
                        deadlineTo,
                        skillId
                )
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<OpportunitySummaryResponse> searchActiveOpportunitySummaries(
            String type,
            String location,
            String workMode,
            String source,
            LocalDateTime deadlineFrom,
            LocalDateTime deadlineTo,
            Long skillId,
            int page,
            int size
    ) {
        String normalizedType = normalize(type);
        String normalizedLocation = location == null || location.isBlank()
                ? null : location.trim();
        String normalizedWorkMode = normalize(workMode);
        String normalizedSource = normalize(source);

        if (normalizedType != null && !List.of(
                "INTERNSHIP", "JOB", "HACKATHON",
                "SCHOLARSHIP", "COMPETITION", "OTHER"
        ).contains(normalizedType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid opportunity type");
        }

        if (normalizedWorkMode != null && !List.of(
                "REMOTE", "HYBRID", "ONSITE"
        ).contains(normalizedWorkMode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid work mode");
        }

        if (deadlineFrom != null && deadlineTo != null
                && deadlineFrom.isAfter(deadlineTo)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Deadline start must not be after deadline end"
            );
        }

        if (skillId != null && skillId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill ID must be positive");
        }

        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));

        return opportunityRepository.searchActiveOpportunitySummaries(
                normalizedType,
                normalizedLocation,
                normalizedWorkMode,
                normalizedSource,
                deadlineFrom,
                deadlineTo,
                skillId,
                PageRequest.of(safePage, safeSize)
        );
    }
    @Transactional(readOnly = true)
    public OpportunityResponse getActiveOpportunity(Long opportunityId) {
        Opportunity opportunity = opportunityRepository
                .findById(opportunityId)
                .filter(Opportunity::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Opportunity not found"
                ));

        return mapToResponse(opportunity);
    }


    @Transactional(readOnly = true)
    public List<OpportunityResponse> getActiveOpportunitiesByIds(
            Collection<Long> opportunityIds
    ) {
        if (opportunityIds == null || opportunityIds.isEmpty()) {
            return List.of();
        }

        return opportunityRepository
                .findByIdInAndActiveTrue(opportunityIds)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }
    private String normalize(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim().toUpperCase();
    }

    @Transactional(readOnly = true)
    public List<OpportunityResponse> getActiveOpportunitiesBySource(
            String source
    ) {
        String normalizedSource = normalize(source);
        return opportunityRepository
                .findBySourceAndActiveTrue(normalizedSource)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private OpportunityResponse mapToResponse(Opportunity opportunity) {
        return new OpportunityResponse(
                opportunity.getId(),
                opportunity.getTitle(),
                opportunity.getOrganization(),
                opportunity.getDescription(),
                opportunity.getOpportunityType(),
                opportunity.getLocation(),
                opportunity.getWorkMode(),
                opportunity.getMinCgpa(),
                opportunity.getTargetGradYear(),
                opportunity.getApplicationUrl(),
                opportunity.getDeadline(),
                opportunity.isActive(),
                opportunity.getCreatedAt(),
                opportunity.getUpdatedAt(),
                opportunity.getSource(),
                opportunity.getSourceId(),
                opportunity.getLastRefreshedAt()
        );
    }
}
