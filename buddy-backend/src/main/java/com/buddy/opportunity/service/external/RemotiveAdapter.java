package com.buddy.opportunity.service.external;

import com.buddy.opportunity.entity.Opportunity;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Remotive-specific adapter.
 * Maps RemotiveJobDto → Opportunity with strict validation and safety rules.
 * HTML processing uses Jsoup for robust tag removal, entity decoding, and
 * malformed HTML handling. No regex fallback is used.
 * <p>
 * CRITICAL SAFETY RESTRICTIONS (enforced by this class):
 * - Deadline MUST remain null (never mapped from publication_date)
 * - Manual opportunities (source = NULL) are never modified by this adapter's output
 * - Source always set to "REMOTIVE"
 * - Source ID preserved from Remotive's external ID
 * - No opportunity skills populated from category or invented tags
 * - HTML stripped from descriptions using Jsoup (robust parsing)
 * - Missing required fields cause record rejection
 * - Application URL must be HTTPS and Remotive-hosted
 * - Field length constraints enforced against Buddy entity metadata
 */
@Service
public class RemotiveAdapter {

    private final Validator validator;

    public RemotiveAdapter(Validator validator) {
        this.validator = validator;
    }

    /**
     * Validates and maps a RemotiveJobDto to a new Opportunity entity.
     * <p>
     * Safety rules enforced:
     * - Deadline never populated (remains null)
     * - Source always "REMOTIVE"
     * - Source ID from Remotive's external ID
     * - Missing/rejected required fields cause IllegalArgumentException
     * - Application URL must be HTTPS and Remotive-hosted (URI validation)
     * - Field length constraints enforced against Buddy entity metadata
     * - Unknown job types map to OTHER
     * - HTML description stripped to plain text using Jsoup
     *
     * @param dto the Remotive job DTO to map (must not be null)
     * @return a new Opportunity entity populated with Remotive data
     * @throws IllegalArgumentException if the DTO is invalid or required fields are missing
     */
    public Opportunity mapToOpportunity(RemotiveJobDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("RemotiveJobDto must not be null");
        }

        // Validate DTO constraints using Jakarta Bean Validation
        Set<ConstraintViolation<RemotiveJobDto>> violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            StringBuilder msg = new StringBuilder("Remotive DTO validation failed:");
            for (ConstraintViolation<RemotiveJobDto> v : violations) {
                msg.append(" ").append(v.getPropertyPath()).append(":").append(v.getMessage()).append("; ");
            }
            throw new IllegalArgumentException(msg.toString());
        }

        // Reject missing/blank ID
        if (dto.getId() == null || dto.getId().trim().isEmpty()) {
            throw new IllegalArgumentException("Remotive job ID must not be null or blank");
        }

        // Reject missing/blank title (max 200 chars enforced by DTO)
        if (dto.getTitle() == null || dto.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Remotive job title must not be null or blank");
        }

        // Reject missing/blank company name (max 200 chars enforced by DTO)
        if (dto.getCompany_name() == null || dto.getCompany_name().trim().isEmpty()) {
            throw new IllegalArgumentException("Remotive company name must not be null or blank");
        }

        // Validate and normalize the application URL using java.net.URI
        String url = validateAndNormalizeUrl(dto.getUrl());

        // Determine opportunity type from job type
        String opportunityType = mapJobTypeToOpportunityType(dto.getJob_type());

        // Map location (allow null if absent)
        String location = mapLocation(dto.getCandidate_required_location());

        // Map description: strip HTML to plain text using Jsoup
        String description = stripHtmlDescriptionJsoup(dto.getDescription());

        // Build the Opportunity entity — deadline intentionally LEFT NULL
        Opportunity opportunity = new Opportunity();
        opportunity.setSource("REMOTIVE");
        opportunity.setSourceId(dto.getId());
        opportunity.setTitle(dto.getTitle().trim());
        opportunity.setOrganization(dto.getCompany_name().trim());
        opportunity.setDescription(description);
        opportunity.setLocation(location);
        opportunity.setOpportunityType(opportunityType);
        // deadline intentionally LEFT NULL — per requirements
        opportunity.setApplicationUrl(url);
        opportunity.setActive(true); // New external imports start active
        opportunity.setLastRefreshedAt(LocalDateTime.now());

        return opportunity;
    }

    /**
     * Validates and normalizes a URL using java.net.URI.
     * <p>
     * Rules:
     * - Must be a well-formed URI
     * - Scheme must be HTTPS (not HTTP, not null)
     * - Host must be remotive.com or an explicitly valid Remotive subdomain
     * - Credentials (user-info) are always rejected
     * - Explicit ports are rejected except the default HTTPS port 443
     * - The original trimmed URL string is returned on success
     * - Malformed URLs are rejected
     * </p>
     *
     * @param rawUrl the raw URL string from the DTO
     * @return the original trimmed URL string after successful validation
     * @throws IllegalArgumentException if the URL is invalid, not HTTPS,
     *                                 contains credentials, has an explicit non-default port,
     *                                 or is not a Remotive host
     */
    private String validateAndNormalizeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("Remotive job URL must not be null or blank");
        }

        String urlStr = rawUrl.trim();

        URI uri;
        try {
            uri = new URI(urlStr);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Remotive job URL is not a well-formed URI: " + urlStr);
        }

        // Reject any URI containing user-info/credentials
        if (uri.getUserInfo() != null && !uri.getUserInfo().isEmpty()) {
            throw new IllegalArgumentException("Remotive job URL must not contain credentials or user-info");
        }

        // Require HTTPS scheme
        if (uri.getScheme() == null || !uri.getScheme().equalsIgnoreCase("https")) {
            throw new IllegalArgumentException("Remotive job URL must use HTTPS scheme");
        }

        // Get the host, normalize to lowercase for comparison
        String host = uri.getHost();
        if (host == null) {
            throw new IllegalArgumentException("Remotive job URL must have a valid host");
        }
        host = host.toLowerCase(Locale.ROOT);

        // Reject explicit ports except the default HTTPS port 443
        int port = uri.getPort();
        if (port != -1) {
            // Reject any explicit port that is not the default HTTPS port 443
            if (port != 443) {
                throw new IllegalArgumentException("Remotive job URL must not contain an explicit port (only default HTTPS port 443 is allowed)");
            }
        }

        // Accept only the verified canonical Remotive host.
        // Subdomains are rejected unless explicitly verified and allowlisted.
        Set<String> allowedHosts = Set.of("remotive.com");
        boolean isRemotiveHost = allowedHosts.contains(host);

        if (!isRemotiveHost) {
            throw new IllegalArgumentException("Remotive job URL must be a Remotive-hosted listing (host: " + host + ")");
        }

        // Return the original trimmed URL string after successful validation
        // Do not reconstruct or rewrite the URL — preserve the canonical form
        return urlStr;
    }

    /**
     * Maps the candidate_required_location field.
     * Normalizes whitespace; returns null if blank after trimming.
     */
    private String mapLocation(String rawLocation) {
        if (rawLocation == null) {
            return null;
        }
        String trimmed = rawLocation.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed;
    }

    /**
     * Maps Remotive job_type to Buddy opportunityType.
     * <p>
     * Rules (normalized to lowercase, separators handled):
     * - internship → INTERNSHIP
     * - full_time, full-time, fulltime → JOB
     * - part_time, part-time, parttime → JOB
     * - contract, freelance → OTHER
     * - unknown or null → OTHER (safe default)
     */
    private String mapJobTypeToOpportunityType(String jobType) {
        if (jobType == null) {
            return "OTHER";
        }

        String normalized = jobType.trim().toLowerCase(Locale.ROOT);

        // Replace separators for consistent matching
        normalized = normalized.replace("_", " ").replace("-", " ");

        // Check internship keywords
        if (normalized.contains("internship") || normalized.contains("intern")) {
            return "INTERNSHIP";
        }

        // Check full-time keywords
        if (normalized.contains("full time") || normalized.contains("fulltime")) {
            return "JOB";
        }

        // Check part-time keywords
        if (normalized.contains("part time") || normalized.contains("parttime")) {
            return "JOB";
        }

        // Check contract/freelance keywords
        if (normalized.contains("contract") || normalized.contains("freelance")) {
            return "OTHER";
        }

        // Unknown or unrecognized → safe default OTHER
        return "OTHER";
    }

    /**
     * Validates a RemotiveJobDto without throwing, returning violation details.
     * Used by tests and calling code.
     * Returns Collections.emptySet() when dto is null.
     */
    public Set<ConstraintViolation<RemotiveJobDto>> validateDto(RemotiveJobDto dto) {
        if (dto == null) {
            return Collections.emptySet();
        }
        return validator.validate(dto);
    }

    /**
     * Strips HTML from a description string using Jsoup exclusively.
     * <p>
     * Jsoup provides robust HTML parsing including:
     * - Safe tag removal (no regex)
     * - HTML entity decoding (&amp; → &, &lt; → <, etc.)
     * - Malformed HTML handling (auto-correction)
     * - Whitespace normalization
     * <p>
     * Returns null for null, blank, or empty input. Returns the extracted
     * plain text otherwise. Jsoup handles malformed HTML leniently; unexpected
     * runtime failures are allowed to propagate (no regex fallback).
     */
    private String stripHtmlDescriptionJsoup(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }

        Document doc = Jsoup.parseBodyFragment(description);
        String text = doc.text();

        if (text == null || text.isBlank()) {
            return null;
        }

        return text.replaceAll("\\s+", " ").trim();
    }
}