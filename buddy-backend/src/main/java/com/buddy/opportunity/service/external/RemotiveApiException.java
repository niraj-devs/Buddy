package com.buddy.opportunity.service.external;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when Remotive API operations fail.
 * Includes HTTP status codes to distinguish between different failure modes.
 */
public class RemotiveApiException extends Exception {

    private final HttpStatus httpStatus;

    public RemotiveApiException(String message, HttpStatus httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public RemotiveApiException(String message, HttpStatus httpStatus, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public boolean isRateLimited() {
        return httpStatus == HttpStatus.TOO_MANY_REQUESTS;
    }

    public boolean isServerError() {
        return httpStatus != null && httpStatus.is5xxServerError();
    }

    public boolean isClientError() {
        return httpStatus != null && httpStatus.is4xxClientError();
    }
}