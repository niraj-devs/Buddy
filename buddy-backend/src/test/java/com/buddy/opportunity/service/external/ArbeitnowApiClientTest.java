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

class ArbeitnowApiClientTest {

    private HttpServer server;
    private ArbeitnowApiClient client;
    private String responseBody;
    private int responseStatus;

    @BeforeEach
    void setUp() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        responseStatus = 200;
        responseBody = """
                {
                  "data": [{
                    "slug": "java-backend-intern",
                    "company_name": "Example GmbH",
                    "title": "Java Backend Intern",
                    "description": "<p>Build APIs</p>",
                    "remote": true,
                    "url": "https://www.arbeitnow.com/jobs/java-backend-intern",
                    "tags": ["Java", "Spring"],
                    "job_types": ["internship"],
                    "location": "Remote",
                    "created_at": "2026-12-27"
                  }],
                  "links": {
                    "next": "https://www.arbeitnow.com/api/job-board-api?page=2"
                  }
                }
                """;

        server.createContext("/api/job-board-api", exchange -> {
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();

        String baseUrl = "http://localhost:" + server.getAddress().getPort()
                + "/api/job-board-api";
        client = new ArbeitnowApiClient(baseUrl, Duration.ofSeconds(3));
    }

    @AfterEach
    void tearDown() {
        if (server != null) server.stop(0);
    }

    @Test
    void fetchJobs_ValidResponse_ReturnsJobsAndPagination() throws Exception {
        ArbeitnowResponseDto result = client.fetchJobs(1);

        assertTrue(result.hasData());
        assertEquals(1, result.getData().size());
        assertEquals("java-backend-intern", result.getData().get(0).getSlug());
        assertEquals("Example GmbH", result.getData().get(0).getCompanyName());
        assertEquals("Java Backend Intern", result.getData().get(0).getTitle());
        assertEquals("internship", result.getData().get(0).getJobTypes().get(0));
        assertNotNull(result.getLinks());
        assertTrue(result.getLinks().getNext().contains("page=2"));
    }

    @Test
    void fetchJobs_EmptyData_ReturnsEmptyList() throws Exception {
        responseBody = """
                {"data": [], "links": {"next": null}}
                """;

        ArbeitnowResponseDto result = client.fetchJobs(1);

        assertTrue(result.hasData());
        assertTrue(result.getData().isEmpty());
    }

    @Test
    void fetchJobs_MissingData_ThrowsBadGateway() {
        responseBody = """
                {"links": {"next": null}}
                """;

        ArbeitnowApiException exception = assertThrows(
                ArbeitnowApiException.class,
                () -> client.fetchJobs(1));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getHttpStatus());
    }

    @Test
    void fetchJobs_NullData_ThrowsBadGateway() {
        responseBody = """
                {"data": null}
                """;

        ArbeitnowApiException exception = assertThrows(
                ArbeitnowApiException.class,
                () -> client.fetchJobs(1));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getHttpStatus());
    }

    @Test
    void fetchJobs_RateLimited_Maps429() {
        responseStatus = 429;

        ArbeitnowApiException exception = assertThrows(
                ArbeitnowApiException.class,
                () -> client.fetchJobs(1));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exception.getHttpStatus());
        assertTrue(exception.isRateLimited());
    }

    @Test
    void fetchJobs_ServerError_Maps500() {
        responseStatus = 500;

        ArbeitnowApiException exception = assertThrows(
                ArbeitnowApiException.class,
                () -> client.fetchJobs(1));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, exception.getHttpStatus());
        assertTrue(exception.isServerError());
    }

    @Test
    void fetchJobs_InvalidJson_ThrowsBadGateway() {
        responseBody = "{invalid-json";

        ArbeitnowApiException exception = assertThrows(
                ArbeitnowApiException.class,
                () -> client.fetchJobs(1));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getHttpStatus());
    }

    @Test
    void fetchJobs_EmptyBody_ThrowsServiceUnavailableOrBadGateway() {
        responseBody = "";

        ArbeitnowApiException exception = assertThrows(
                ArbeitnowApiException.class,
                () -> client.fetchJobs(1));

        assertTrue(
                exception.getHttpStatus() == HttpStatus.SERVICE_UNAVAILABLE
                        || exception.getHttpStatus() == HttpStatus.BAD_GATEWAY
        );
    }

    @Test
    void fetchJobs_InvalidPage_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> client.fetchJobs(0));
        assertThrows(IllegalArgumentException.class, () -> client.fetchJobs(-1));
    }
}