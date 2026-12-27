package com.buddy.opportunity.service.external;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Validated configuration properties for Remotive API synchronization.
 * Bound from 'buddy.sync.remotive' prefix in application.yml/application.properties.
 * Ingestion is disabled by default (enabled=false) per Remotive terms of use.
 */
@ConfigurationProperties(prefix = "buddy.sync.remotive")
public record RemotiveSyncProperties(

    /**
     * Enable/disable Remotive ingestion.
     * Defaults to false per Remotive TOS.
     * Must be explicitly enabled after written permission is obtained.
     */
    @DefaultValue("false") boolean enabled,

    /**
     * Base URL for Remotive API.
     * Default: https://remotive.com
     */
    @DefaultValue("https://remotive.com") String baseUrl,

    /**
     * Timeout for HTTP requests to Remotive API.
     * Default: 10s
     */
    @DefaultValue("10s") Duration timeout,

    /**
     * Maximum number of API requests per day (Remotive TOS limit).
     * Default: 4 (per Remotive recommendations)
     */
    @DefaultValue("4") int maxRequestsPerDay
) {
    /**
     * The Remotive API endpoint for remote jobs.
     * Returns a JSON object containing jobs array.
     */
    public static final String REMOTE_JOBS_ENDPOINT = "/api/remote-jobs";
}