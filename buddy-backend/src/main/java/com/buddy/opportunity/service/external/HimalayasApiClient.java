package com.buddy.opportunity.service.external;

import tools.jackson.databind.JsonNode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class HimalayasApiClient {

    private static final String API_URL = "https://himalayas.app";
    private static final int PAGE_LIMIT = 20;
    private static final int MAX_PAGES = 100;
    private static final long PAGE_DELAY_MS = 1100;

    private final RestClient restClient;

    public HimalayasApiClient() {
        this(API_URL);
    }

    HimalayasApiClient(String baseUrl) {
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    public List<JsonNode> fetchAllJobs() {
        List<JsonNode> jobs = new ArrayList<>();
        Set<String> visitedCursors = new HashSet<>();
        String cursor = null;
        int pagesFetched = 0;

        do {
            if (pagesFetched >= MAX_PAGES) {
                throw new IllegalStateException(
                        "Himalayas API pagination exceeded the 100-page safety limit");
            }

            if (cursor != null && !visitedCursors.add(cursor)) {
                throw new IllegalStateException(
                        "Himalayas API returned a repeated pagination cursor");
            }

            final String currentCursor = cursor;

            JsonNode response = restClient.get()
                    .uri(uriBuilder -> {
                        var builder = uriBuilder
                                .path("/jobs/api")
                                .queryParam("limit", PAGE_LIMIT);

                        if (currentCursor != null) {
                            builder.queryParam("cursor", currentCursor);
                        }

                        return builder.build();
                    })
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null || !response.path("jobs").isArray()) {
                throw new IllegalStateException(
                        "Himalayas API returned an invalid jobs response");
            }

            response.path("jobs").forEach(jobs::add);
            pagesFetched++;

            JsonNode nextCursor = response.get("nextCursor");
            cursor = nextCursor == null || nextCursor.isNull()
                    || nextCursor.asText().isBlank()
                    ? null
                    : nextCursor.asText();

            if (cursor != null) {
                try {
                    Thread.sleep(PAGE_DELAY_MS);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(
                            "Himalayas synchronization was interrupted", exception);
                }
            }
        } while (cursor != null);

        return jobs;
    }
}
