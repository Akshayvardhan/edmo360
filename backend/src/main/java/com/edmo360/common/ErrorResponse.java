package com.edmo360.common;

import java.util.List;
import java.util.Map;

/**
 * The shape of every error the API returns.
 *
 * @param reasons why a gate refused the action
 * @param fields  validation messages by field name
 */
public record ErrorResponse(String code, String message, List<String> reasons, Map<String, String> fields) {

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, List.of(), Map.of());
    }
}
