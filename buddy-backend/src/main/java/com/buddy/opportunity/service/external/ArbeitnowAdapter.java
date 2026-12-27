package com.buddy.opportunity.service.external;

import com.buddy.opportunity.entity.Opportunity;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class ArbeitnowAdapter {

    public Opportunity mapToOpportunity(ArbeitnowJobDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Arbeitnow job must not be null");
        }

        String slug = required(dto.getSlug(), "slug", 100);
        String title = required(dto.getTitle(), "title", 200);
        String company = required(dto.getCompanyName(), "company_name", 200);
        String url = validateUrl(dto.getUrl());

        Opportunity opportunity = new Opportunity();
        opportunity.setSource("ARBEITNOW");
        opportunity.setSourceId(slug);
        opportunity.setTitle(title);
        opportunity.setOrganization(company);
        opportunity.setDescription(cleanDescription(dto.getDescription()));
        opportunity.setLocation(normalize(dto.getLocation()));
        opportunity.setOpportunityType(mapJobType(dto.getJobTypes()));
        opportunity.setWorkMode(Boolean.TRUE.equals(dto.getRemote()) ? "REMOTE" : null);
        opportunity.setApplicationUrl(url);
        opportunity.setActive(true);
        opportunity.setLastRefreshedAt(LocalDateTime.now());

        return opportunity;
    }

    private String required(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Arbeitnow " + field + " must not be blank");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException("Arbeitnow " + field + " exceeds " + maxLength + " characters");
        }
        return normalized;
    }

    private String validateUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("Arbeitnow job URL must not be blank");
        }

        try {
            URI uri = new URI(rawUrl.trim());
            String host = uri.getHost();

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || host == null
                    || !(host.equalsIgnoreCase("arbeitnow.com")
                    || host.equalsIgnoreCase("www.arbeitnow.com"))
                    || uri.getUserInfo() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443)) {
                throw new IllegalArgumentException("Arbeitnow job URL must be an HTTPS Arbeitnow URL");
            }

            return rawUrl.trim();
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Invalid Arbeitnow job URL", exception);
        }
    }

    private String mapJobType(List<String> jobTypes) {
        if (jobTypes == null || jobTypes.isEmpty()) {
            return "OTHER";
        }

        for (String type : jobTypes) {
            if (type == null) continue;
            String normalized = type.trim().toLowerCase(Locale.ROOT)
                    .replace('_', ' ').replace('-', ' ');

            if (normalized.contains("intern")) return "INTERNSHIP";
        }

        for (String type : jobTypes) {
            if (type == null) continue;
            String normalized = type.trim().toLowerCase(Locale.ROOT)
                    .replace('_', ' ').replace('-', ' ');

            if (normalized.contains("full time") || normalized.contains("part time")
                    || normalized.equals("fulltime") || normalized.equals("parttime")) {
                return "JOB";
            }
        }

        return "OTHER";
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String cleanDescription(String value) {
        if (value == null || value.isBlank()) return null;
        String cleaned = Jsoup.parseBodyFragment(value).text();
        return cleaned.isBlank() ? null : cleaned.replaceAll("\\s+", " ").trim();
    }
}
