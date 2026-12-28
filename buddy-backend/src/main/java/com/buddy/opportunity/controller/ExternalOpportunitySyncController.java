package com.buddy.opportunity.controller;

import com.buddy.opportunity.service.ExternalOpportunityPersistenceService.SyncResult;
import com.buddy.opportunity.service.ExternalOpportunitySyncService;
import com.buddy.opportunity.service.external.ArbeitnowApiException;
import com.buddy.opportunity.service.external.RemotiveApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/opportunities/sync")
public class ExternalOpportunitySyncController {

    private static final Logger log = LoggerFactory.getLogger(ExternalOpportunitySyncController.class);

    private final ExternalOpportunitySyncService syncService;

    public ExternalOpportunitySyncController(ExternalOpportunitySyncService syncService) {
        this.syncService = syncService;
    }

    @PostMapping("/himalayas")
    public SyncResult syncHimalayas() {
        try {
            return syncService.syncHimalayas();
        } catch (RestClientException | IllegalStateException exception) {
            log.error("Himalayas API synchronization failed", exception);
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Himalayas API synchronization failed",
                    exception);
        }
    }

    @PostMapping("/arbeitnow")
    public SyncResult syncArbeitnow() {
        try {
            return syncService.syncArbeitnow();
        } catch (ArbeitnowApiException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Arbeitnow API synchronization failed", exception);
        }
    }

    @PostMapping("/remotive")
    public SyncResult syncRemotive() {
        try {
            return syncService.syncRemotive();
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage(), exception);
        } catch (RemotiveApiException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Remotive API synchronization failed", exception);
        }
    }
}

