package com.portfolio.helpdesk.exception;

import java.time.Instant;
import java.util.List;

/**
 * Standard body for every error returned by the API, so clients always get the same shape.
 *
 * @param timestamp   when the error happened (UTC)
 * @param status      HTTP status code (400, 401, 404...)
 * @param message     human readable description
 * @param path        URL that was called
 * @param fieldErrors validation problems per field (empty when not a validation error)
 */
public record ApiError(
        Instant timestamp,
        int status,
        String message,
        String path,
        List<FieldError> fieldErrors) {

    public record FieldError(String field, String message) {
    }

    public static ApiError of(int status, String message, String path) {
        return new ApiError(Instant.now(), status, message, path, List.of());
    }
}
