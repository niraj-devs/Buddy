package com.buddy.opportunity.service.external;

import tools.jackson.databind.JsonNode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.*;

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
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    public BatchResult fetchBatch(String startingCursor, int maxPages) {
        if (maxPages < 1 || maxPages > 10) {
            throw new IllegalArgumentException("Batch size must be between 1 and 10 pages");
        }

        List<JsonNode> jobs = new ArrayList<>();
        Set<String> visitedCursors = new HashSet<>();
        String cursor = startingCursor;

        for (int page = 0; page < maxPages; page++) {
            if (cursor != null && !visitedCursors.add(cursor)) {
                throw new IllegalStateException("Himalayas API returned a repeated pagination cursor");
            }

            final String currentCursor = cursor;

            JsonNode response = restClient.get()
                    .uri(uriBuilder -> {
                        var builder = uriBuilder.path("/jobs/api")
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
                throw new IllegalStateException("Himalayas API returned an invalid jobs response");
            }

            response.path("jobs").forEach(jobs::add);

            JsonNode next = response.get("nextCursor");
            cursor = next == null || next.isNull() || next.asText().isBlank()
                    ? null : next.asText();

            if (cursor == null) {
                return new BatchResult(jobs, null, true);
            }

            if (page + 1 < maxPages) {
                try {
                    Thread.sleep(PAGE_DELAY_MS);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Himalayas synchronization interrupted", exception);
                }
            }
        }

        return new BatchResult(jobs, cursor, false);
    }

    public List<JsonNode> fetchAllJobs() {
        List<JsonNode> jobs = new ArrayList<>();
        String cursor = null;
        Set<String> visited = new HashSet<>();
        int pages = 0;

        do {
            if (pages >= MAX_PAGES) {
                throw new IllegalStateException("Himalayas API pagination exceeded the 100-page safety limit");
            }

            BatchResult batch = fetchBatch(cursor, Math.min(10, MAX_PAGES - pages));
            jobs.addAll(batch.jobs());
            pages += (int) Math.ceil((double) batch.jobs().size() / PAGE_LIMIT);

            cursor = batch.nextCursor();
            if (cursor != null && !visited.add(cursor)) {
                throw new IllegalStateException("Himalayas API returned a repeated pagination cursor");
            }
        } while (cursor != null);

        return jobs;
    }

    public record BatchResult(List<JsonNode> jobs, String nextCursor, boolean complete) {}
}