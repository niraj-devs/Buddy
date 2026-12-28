package com.buddy.opportunity.service;

import com.buddy.opportunity.entity.Opportunity;
import com.buddy.opportunity.repository.OpportunityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class ExternalOpportunityPersistenceService {

    private final OpportunityRepository repository;

    public ExternalOpportunityPersistenceService(OpportunityRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SyncResult persist(String source, List<Opportunity> incoming) {
        return persist(source, incoming, incoming.size(), true);
    }

    @Transactional
    public SyncResult persist(String source, List<Opportunity> incoming, int fetched) {
        return persist(source, incoming, fetched, true);
    }

    @Transactional
    public SyncResult persist(
            String source, List<Opportunity> incoming, int fetched, boolean syncComplete) {

        int inserted = 0;
        int updated = 0;
        LocalDateTime refreshedAt = LocalDateTime.now();
        LocalDateTime utcNow = LocalDateTime.now(ZoneOffset.UTC);

        for (Opportunity candidate : incoming) {
            List<Opportunity> matches = repository.findBySourceAndSourceId(
                    source, candidate.getSourceId());

            Opportunity target;
            if (matches.isEmpty()) {
                target = candidate;
                target.setActive(true);
                inserted++;
            } else {
                target = matches.get(0);
                target.setTitle(candidate.getTitle());
                target.setOrganization(candidate.getOrganization());
                target.setDescription(candidate.getDescription());
                target.setOpportunityType(candidate.getOpportunityType());
                target.setLocation(candidate.getLocation());
                target.setWorkMode(candidate.getWorkMode());
                target.setApplicationUrl(candidate.getApplicationUrl());
                if ("HIMALAYAS".equals(source)) {
                    target.setDeadline(candidate.getDeadline());
                }
                updated++;
            }

            target.setSource(source);
            target.setSourceId(candidate.getSourceId());
            target.setLastRefreshedAt(refreshedAt);
            repository.save(target);
        }

        if ("HIMALAYAS".equals(source) && syncComplete) {
            repository.deactivateExpiredBySource(source, utcNow);
        }

        return new SyncResult(source, fetched, inserted, updated);
    }

    public record SyncResult(String source, int fetched, int inserted, int updated) {}
}