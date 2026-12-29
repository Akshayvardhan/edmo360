package com.edmo360.common;

import org.springframework.http.HttpStatus;

import java.util.List;

/** A request the business rules refuse. The message is written for the person using the app. */
public class DomainException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final List<String> reasons;

    private DomainException(HttpStatus status, String code, String message, List<String> reasons) {
        super(message);
        this.status = status;
        this.code = code;
        this.reasons = List.copyOf(reasons);
    }

    public static DomainException notFound(String message) {
        return new DomainException(HttpStatus.NOT_FOUND, "NOT_FOUND", message, List.of());
    }

    /** The request is valid, but not in the current state of the campaign. */
    public static DomainException conflict(String code, String message) {
        return new DomainException(HttpStatus.CONFLICT, code, message, List.of());
    }

    /** An approval gate is closed. Each reason is something the user can fix. */
    public static DomainException blocked(String code, String message, List<String> reasons) {
        return new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, code, message, reasons);
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public List<String> reasons() {
        return reasons;
    }
}
