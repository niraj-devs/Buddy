package com.buddy.opportunity.service.external;

import com.buddy.opportunity.entity.Opportunity;
import tools.jackson.databind.JsonNode;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class HimalayasAdapter {

    public Opportunity mapToOpportunity(JsonNode job) {
        if (job == null || !job.isObject()) {
            throw new IllegalArgumentException("Himalayas job must be an object");
        }

        String guid = required(job, "guid", 100);
        String title = required(job, "title", 200);
        String company = required(job, "companyName", 200);
        String applicationLink = required(job, "applicationLink", 1000);

        validateHimalayasUrl(guid);
        validateHttpsUrl(applicationLink);

        Opportunity opportunity = new Opportunity();
        opportunity.setSource("HIMALAYAS");
        opportunity.setSourceId(guid);
        opportunity.setTitle(title);
        opportunity.setOrganization(company);
        opportunity.setDescription(cleanDescription(
                firstNonBlank(job, "description", "excerpt")));
        opportunity.setLocation(joinArray(job.path("locationRestrictions")));
        opportunity.setOpportunityType(mapEmploymentType(
                text(job, "employmentType")));
        opportunity.setWorkMode("REMOTE");
        opportunity.setApplicationUrl(applicationLink);
        LocalDateTime deadline = mapExpiry(job.path("expiryDate"));
        if (deadline != null && !deadline.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new IllegalArgumentException("Himalayas job has expired");
        }
        opportunity.setDeadline(deadline);
        opportunity.setActive(true);
        opportunity.setLastRefreshedAt(LocalDateTime.now());

        return opportunity;
    }

    private String required(JsonNode job, String field, int maxLength) {
        String value = text(job, field);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Himalayas " + field + " must not be blank");
        }

        if (value.length() > maxLength) {
            throw new IllegalArgumentException(
                    "Himalayas " + field + " exceeds " + maxLength + " characters");
        }

        return value;
    }

    private String text(JsonNode job, String field) {
        JsonNode value = job.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private String firstNonBlank(JsonNode job, String first, String second) {
        String value = text(job, first);
        return value == null || value.isBlank() ? text(job, second) : value;
    }

    private void validateHimalayasUrl(String value) {
        validateHttpsUrl(value);
        URI uri = URI.create(value);
        String host = uri.getHost();

        if (host == null || !(host.equalsIgnoreCase("himalayas.app")
                || host.equalsIgnoreCase("www.himalayas.app"))) {
            throw new IllegalArgumentException(
                    "Himalayas guid must use the official Himalayas domain");
        }
    }

    private void validateHttpsUrl(String value) {
        try {
            URI uri = URI.create(value);
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getUserInfo() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443)) {
                throw new IllegalArgumentException("Invalid HTTPS URL");
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Himalayas URL is invalid", exception);
        }
    }

    private String joinArray(JsonNode array) {
        if (array == null || !array.isArray()) return null;

        List<String> values = new ArrayList<>();
        array.forEach(value -> {
            if (value.isTextual() && !value.asText().isBlank()) {
                values.add(value.asText().trim());
            }
        });

        if (values.isEmpty()) return null;

        String joined = String.join(", ", values);
        return joined.length() > 200 ? joined.substring(0, 200) : joined;
    }

    private String mapEmploymentType(String value) {
        if (value == null) return "OTHER";

        String normalized = value.toLowerCase(Locale.ROOT);
        if (normalized.contains("intern")) return "INTERNSHIP";
        if (normalized.contains("full time")
                || normalized.contains("part time")
                || normalized.contains("contract")
                || normalized.contains("contractor")) return "JOB";

        return "OTHER";
    }

    private LocalDateTime mapExpiry(JsonNode expiryDate) {
        if (expiryDate == null || expiryDate.isMissingNode() || expiryDate.isNull()) return null;
        if (!expiryDate.canConvertToLong()) {
            throw new IllegalArgumentException("Himalayas expiryDate must be a Unix timestamp");
        }

        return LocalDateTime.ofInstant(
                Instant.ofEpochSecond(expiryDate.asLong()),
                ZoneOffset.UTC);
    }

    private String cleanDescription(String value) {
        if (value == null || value.isBlank()) return null;

        String cleaned = Jsoup.parseBodyFragment(value).text()
                .replaceAll("\\s+", " ").trim();

        return cleaned.isBlank() ? null : cleaned;
    }
}
