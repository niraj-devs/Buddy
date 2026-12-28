package com.buddy.opportunity.service;

import com.buddy.opportunity.entity.Opportunity;
import com.buddy.opportunity.service.external.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

@Service
public class ExternalOpportunitySyncService {

    private static final Logger log =
            LoggerFactory.getLogger(ExternalOpportunitySyncService.class);

    private final HimalayasApiClient himalayasClient;
    private final HimalayasAdapter himalayasAdapter;
    private final ArbeitnowApiClient arbeitnowClient;
    private final ArbeitnowAdapter arbeitnowAdapter;
    private final RemotiveApiClient remotiveClient;
    private final RemotiveAdapter remotiveAdapter;
    private final RemotiveSyncProperties remotiveProperties;
    private final ExternalOpportunityPersistenceService persistence;
    private String himalayasCursor;

    public ExternalOpportunitySyncService(
            HimalayasApiClient himalayasClient,
            HimalayasAdapter himalayasAdapter,
            ArbeitnowApiClient arbeitnowClient,
            ArbeitnowAdapter arbeitnowAdapter,
            RemotiveApiClient remotiveClient,
            RemotiveAdapter remotiveAdapter,
            RemotiveSyncProperties remotiveProperties,
            ExternalOpportunityPersistenceService persistence) {
        this.himalayasClient = himalayasClient;
        this.himalayasAdapter = himalayasAdapter;
        this.arbeitnowClient = arbeitnowClient;
        this.arbeitnowAdapter = arbeitnowAdapter;
        this.remotiveClient = remotiveClient;
        this.remotiveAdapter = remotiveAdapter;
        this.remotiveProperties = remotiveProperties;
        this.persistence = persistence;
    }

    public synchronized ExternalOpportunityPersistenceService.SyncResult syncHimalayas() {
        var batch = himalayasClient.fetchBatch(himalayasCursor, 10);

        List<Opportunity> opportunities =
                mapValid(batch.jobs(), himalayasAdapter::mapToOpportunity, "HIMALAYAS");

        var result = persistence.persist(
                "HIMALAYAS",
                opportunities,
                batch.jobs().size(),
                batch.complete()
        );

        himalayasCursor = batch.nextCursor();

        log.info("Himalayas sync batch completed: fetched={}, inserted={}, updated={}, complete={}",
                result.fetched(), result.inserted(), result.updated(), batch.complete());

        return result;
    }

    public ExternalOpportunityPersistenceService.SyncResult syncArbeitnow()
            throws ArbeitnowApiException {
        var response = arbeitnowClient.fetchJobs(1);
        List<Opportunity> opportunities =
                mapValid(response.getData(), arbeitnowAdapter::mapToOpportunity, "ARBEITNOW");
        return persistence.persist("ARBEITNOW", opportunities, response.getData().size());
    }

    public ExternalOpportunityPersistenceService.SyncResult syncRemotive()
            throws RemotiveApiException {
        if (!remotiveProperties.enabled()) {
            throw new IllegalStateException(
                    "Remotive sync is disabled. Enable it only after obtaining permission.");
        }

        var response = remotiveClient.fetchRemoteJobs();
        List<Opportunity> opportunities =
                mapValid(response.getJobs(), remotiveAdapter::mapToOpportunity, "REMOTIVE");
        return persistence.persist("REMOTIVE", opportunities, response.getJobs().size());
    }

    private <T> List<Opportunity> mapValid(
            List<T> jobs,
            Function<T, Opportunity> mapper,
            String source) {
        List<Opportunity> valid = new ArrayList<>();

        for (T job : jobs) {
            try {
                valid.add(mapper.apply(job));
            } catch (IllegalArgumentException exception) {
                log.warn("Skipping invalid {} job: {}", source, exception.getMessage());
            }
        }

        return valid;
    }
}
