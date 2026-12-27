package com.buddy.opportunity.service.external;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

@Component
public class ArbeitnowApiClient {

    private static final String DEFAULT_BASE_URL =
            "https://www.arbeitnow.com/api/job-board-api";

    private final RestClient restClient;
    private final String baseUrl;

    public ArbeitnowApiClient() {
        this(DEFAULT_BASE_URL, Duration.ofSeconds(10));
    }

    ArbeitnowApiClient(String baseUrl, Duration timeout) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("Arbeitnow API URL must not be blank");
        }
        if (timeout == null || timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("Timeout must be positive");
        }

        this.baseUrl = baseUrl;

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    public ArbeitnowResponseDto fetchJobs(int page)
            throws ArbeitnowApiException {

        if (page < 1) {
            throw new IllegalArgumentException("Page must be at least 1");
        }

        try {
            ArbeitnowResponseDto body = restClient.get()
                    .uri(baseUrl + "?page=" + page)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw new HttpStatusFailure(
                                response.getStatusCode().value());
                    })
                    .body(ArbeitnowResponseDto.class);

            if (body == null || !body.hasData()) {
                throw new ArbeitnowApiException(
                        "Arbeitnow API response is missing the data array",
                        HttpStatus.BAD_GATEWAY);
            }

            return body;

        } catch (HttpStatusFailure exception) {
            HttpStatus status = HttpStatus.resolve(exception.statusCode);
            if (status == null) {
                status = HttpStatus.BAD_GATEWAY;
            }

            throw new ArbeitnowApiException(
                    "Arbeitnow API returned HTTP " + exception.statusCode,
                    status,
                    exception);

        } catch (RestClientException exception) {
            if (hasConversionFailure(exception)) {
                throw new ArbeitnowApiException(
                        "Arbeitnow API returned invalid JSON",
                        HttpStatus.BAD_GATEWAY,
                        exception);
            }

            throw new ArbeitnowApiException(
                    "Network failure or timeout fetching from Arbeitnow",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    exception);
        }
    }

    private boolean hasConversionFailure(Throwable exception) {
        for (Throwable current = exception;
             current != null;
             current = current.getCause()) {
            if (current instanceof HttpMessageConversionException) {
                return true;
            }
        }
        return false;
    }

    private static final class HttpStatusFailure extends RuntimeException {
        private final int statusCode;

        private HttpStatusFailure(int statusCode) {
            this.statusCode = statusCode;
        }
    }
}