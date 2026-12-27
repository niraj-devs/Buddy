package com.buddy.opportunity.service.external;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Objects;

@Component
public class RemotiveApiClient {

    private static final String DEFAULT_BASE_URL = "https://remotive.com";
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);

    private final RestClient restClient;
    private final String baseUrl;

    public RemotiveApiClient(RemotiveSyncProperties properties) {
        Objects.requireNonNull(properties, "RemotiveSyncProperties must not be null");

        this.baseUrl = properties.baseUrl() == null || properties.baseUrl().isBlank()
                ? DEFAULT_BASE_URL
                : properties.baseUrl().replaceAll("/+$", "");

        Duration timeout = properties.timeout();
        if (timeout == null || timeout.isZero() || timeout.isNegative()) {
            timeout = DEFAULT_TIMEOUT;
        }

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    public RemotiveResponseDto fetchRemoteJobs() throws RemotiveApiException {
        try {
            ResponseEntity<RemotiveResponseDto> response = restClient.get()
                    .uri(baseUrl + RemotiveSyncProperties.REMOTE_JOBS_ENDPOINT)
                    .accept(org.springframework.http.MediaType.APPLICATION_JSON)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, clientResponse) -> {
                        throw new HttpStatusFailure(
                                clientResponse.getStatusCode().value()
                        );
                    })
                    .toEntity(RemotiveResponseDto.class);

            RemotiveResponseDto body = response.getBody();

            if (body == null) {
                throw new RemotiveApiException(
                        "Empty HTTP response body from Remotive API",
                        HttpStatus.BAD_GATEWAY
                );
            }

            if (!body.hasJobs()) {
                throw new RemotiveApiException(
                        "Remotive API response is missing the jobs array",
                        HttpStatus.BAD_GATEWAY
                );
            }

            return body;

        } catch (HttpStatusFailure exception) {
            int statusCode = exception.getStatusCode();

            if (statusCode == HttpStatus.TOO_MANY_REQUESTS.value()) {
                throw new RemotiveApiException(
                        "Rate limited (429) by Remotive API",
                        HttpStatus.TOO_MANY_REQUESTS,
                        exception
                );
            }

            HttpStatus status = HttpStatus.resolve(statusCode);
            if (status == null) {
                status = HttpStatus.BAD_GATEWAY;
            }

            throw new RemotiveApiException(
                    "Remotive API returned HTTP " + statusCode,
                    status,
                    exception
            );

        } catch (RestClientException exception) {
            if (isMessageConversionFailure(exception)) {
                throw new RemotiveApiException(
                        "Remotive API returned an invalid JSON response",
                        HttpStatus.BAD_GATEWAY,
                        exception
                );
            }

            throw new RemotiveApiException(
                    "Network failure or timeout fetching from Remotive API",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    exception
            );
        }
    }

    private boolean isMessageConversionFailure(Throwable exception) {
        Throwable current = exception;

        while (current != null) {
            if (current instanceof HttpMessageConversionException) {
                return true;
            }
            current = current.getCause();
        }

        return false;
    }

    private static final class HttpStatusFailure extends RuntimeException {

        private final int statusCode;

        private HttpStatusFailure(int statusCode) {
            super("Remotive API returned HTTP " + statusCode);
            this.statusCode = statusCode;
        }

        private int getStatusCode() {
            return statusCode;
        }
    }
}
