package com.buddy.opportunity.service.external;

import org.springframework.http.HttpStatus;

public class ArbeitnowApiException extends Exception {

    private final HttpStatus httpStatus;

    public ArbeitnowApiException(String message, HttpStatus httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public ArbeitnowApiException(String message, HttpStatus httpStatus, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() { return httpStatus; }

    public boolean isRateLimited() {
        return httpStatus == HttpStatus.TOO_MANY_REQUESTS;
    }

    public boolean isServerError() {
        return httpStatus != null && httpStatus.is5xxServerError();
    }
}