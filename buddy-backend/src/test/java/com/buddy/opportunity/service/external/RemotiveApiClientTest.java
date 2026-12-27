package com.buddy.opportunity.service.external;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class RemotiveApiClientTest {

    private HttpServer server;
    private RemotiveApiClient client;

    @BeforeEach
    void setUp() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.start();

        RemotiveSyncProperties properties = new RemotiveSyncProperties(
                false,
                "http://localhost:" + server.getAddress().getPort(),
                Duration.ofSeconds(3),
                4
        );

        client = new RemotiveApiClient(properties);
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void fetchRemoteJobs_successfulResponse_deserializesJobs() throws Exception {
        String json = """
                {
                  "0-legal-notice": "Remotive test",
                  "job-count": 1,
                  "jobs": [
                    {
                      "id": "12345",
                      "url": "https://remotive.com/remote-jobs/test-1",
                      "title": "Java Backend Developer",
                      "company_name": "Test Company",
                      "job_type": "full_time",
                      "publication_date": "2024-01-15T10:30:00"
                    }
                  ]
                }
                """;

        respond(200, json);

        RemotiveResponseDto result = client.fetchRemoteJobs();

        assertNotNull(result);
        assertEquals(1, result.getJobs().size());
        assertEquals("Java Backend Developer", result.getJobs().get(0).getTitle());
        assertEquals("Remotive test", result.getLegalNotice());
        assertEquals(1, result.getJobCount());
    }

    @Test
    void fetchRemoteJobs_emptyJobsArray_returnsEmptyList() throws Exception {
        respond(200, """
                {
                  "0-legal-notice": "Remotive test",
                  "job-count": 0,
                  "jobs": []
                }
                """);

        RemotiveResponseDto result = client.fetchRemoteJobs();

        assertNotNull(result);
        assertTrue(result.getJobs().isEmpty());
    }

    @Test
    void fetchRemoteJobs_missingJobsField_throwsBadGatewayException() throws Exception {
        respond(200, """
                {
                  "0-legal-notice": "Remotive test",
                  "job-count": 0
                }
                """);

        RemotiveApiException exception = assertThrows(
                RemotiveApiException.class,
                () -> client.fetchRemoteJobs()
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getHttpStatus());
    }

    @Test
    void fetchRemoteJobs_nullJobsField_throwsBadGatewayException() throws Exception {
        respond(200, """
                {
                  "0-legal-notice": "Remotive test",
                  "job-count": 0,
                  "jobs": null
                }
                """);

        RemotiveApiException exception = assertThrows(
                RemotiveApiException.class,
                () -> client.fetchRemoteJobs()
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getHttpStatus());
    }
    @Test
    void fetchRemoteJobs_rateLimited_throws429Exception() throws Exception {
        respond(429, "{\"error\":\"Too many requests\"}");

        RemotiveApiException exception = assertThrows(
                RemotiveApiException.class,
                () -> client.fetchRemoteJobs()
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exception.getHttpStatus());
        assertTrue(exception.isRateLimited());
    }

    @Test
    void fetchRemoteJobs_serverError_throwsServiceError() throws Exception {
        respond(500, "{\"error\":\"Internal server error\"}");

        RemotiveApiException exception = assertThrows(
                RemotiveApiException.class,
                () -> client.fetchRemoteJobs()
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, exception.getHttpStatus());
        assertTrue(exception.isServerError());
    }

    @Test
    void fetchRemoteJobs_malformedJson_throwsBadGatewayException() throws Exception {
        respond(200, "{ invalid json");

        RemotiveApiException exception = assertThrows(
                RemotiveApiException.class,
                () -> client.fetchRemoteJobs()
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getHttpStatus());
    }

    @Test
    void fetchRemoteJobs_emptyResponseBody_throwsBadGatewayException() throws Exception {
        respond(200, "");

        RemotiveApiException exception = assertThrows(
                RemotiveApiException.class,
                () -> client.fetchRemoteJobs()
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getHttpStatus());
    }

    private void respond(int status, String body) {
        server.createContext("/api/remote-jobs", exchange -> {
            byte[] response = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json"
            );

            exchange.sendResponseHeaders(status, response.length);
            try (var output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
    }
}