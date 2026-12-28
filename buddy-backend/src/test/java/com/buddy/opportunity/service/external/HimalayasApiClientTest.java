package com.buddy.opportunity.service.external;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class HimalayasApiClientTest {

    private HttpServer server;
    private HimalayasApiClient client;

    @BeforeEach
    void setUp() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.start();
        client = new HimalayasApiClient(
                "http://localhost:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        if (server != null) server.stop(0);
    }

    @Test
    void fetchAllJobs_multiplePages_returnsAllJobs() {
        AtomicInteger requests = new AtomicInteger();

        server.createContext("/jobs/api", exchange -> {
            int page = requests.incrementAndGet();
            String body = page == 1
                    ? """
                      {"jobs":[{"title":"Job One"}],"nextCursor":"page-2"}
                      """
                    : """
                      {"jobs":[{"title":"Job Two"}],"nextCursor":null}
                      """;
            respond(exchange, 200, body);
        });

        var result = client.fetchAllJobs();

        assertEquals(2, result.size());
        assertEquals("Job One", result.get(0).path("title").asText());
        assertEquals("Job Two", result.get(1).path("title").asText());
        assertEquals(2, requests.get());
    }

    @Test
    void fetchAllJobs_emptyJobs_returnsEmptyList() {
        server.createContext("/jobs/api", exchange ->
                respond(exchange, 200, """
                        {"jobs":[],"nextCursor":null}
                        """));

        assertTrue(client.fetchAllJobs().isEmpty());
    }

    @Test
    void fetchAllJobs_repeatedCursor_throwsException() {
        AtomicInteger requests = new AtomicInteger();

        server.createContext("/jobs/api", exchange -> {
            requests.incrementAndGet();
            respond(exchange, 200, """
                    {"jobs":[{"title":"Job"}],"nextCursor":"same-cursor"}
                    """);
        });

        assertThrows(IllegalStateException.class, () -> client.fetchAllJobs());
        assertEquals(2, requests.get());
    }

    @Test
    void fetchAllJobs_missingJobsField_throwsException() {
        server.createContext("/jobs/api", exchange ->
                respond(exchange, 200, """
                        {"nextCursor":null}
                        """));

        assertThrows(IllegalStateException.class, () -> client.fetchAllJobs());
    }

    private void respond(
            com.sun.net.httpserver.HttpExchange exchange,
            int status,
            String body) throws java.io.IOException {
        byte[] response = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, response.length);
        try (var output = exchange.getResponseBody()) {
            output.write(response);
        }
    }
}
