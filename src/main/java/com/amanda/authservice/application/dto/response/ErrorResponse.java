package com.amanda.authservice.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        String error,
        String message,
        List<String> details,
        Long retryAfter
) {
    public ErrorResponse(String error, String message) {
        this(error, message, null, null);
    }

    public ErrorResponse(String error, String message, List<String> details) {
        this(error, message, details, null);
    }
}
