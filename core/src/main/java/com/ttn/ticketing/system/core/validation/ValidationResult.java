package com.ttn.ticketing.system.core.validation;

import com.ttn.ticketing.system.core.exception.TicketException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Immutable holder of field-level validation errors.
 * Use {@link Builder} to collect errors, then call {@link Builder#build()}.
 */
public final class ValidationResult {

    private final Map<String, String> fieldErrors;

    private ValidationResult(Map<String, String> errors) {
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(errors));
    }

    private static final ValidationResult VALID = new ValidationResult(Collections.emptyMap());

    public static ValidationResult ok() { return VALID; }

    public static Builder builder() { return new Builder(); }

    /** Returns true when no field errors were recorded. */
    public boolean isValid() { return fieldErrors.isEmpty(); }

    /** Map of field name → error message; empty when valid. */
    public Map<String, String> getFieldErrors() { return fieldErrors; }

    /**
     * Throws a {@link TicketException} with code {@code VALIDATION_FAILED} if not valid.
     * No-op when valid.
     */
    public void throwIfInvalid() {
        if (!isValid()) {
            throw TicketException.validationFailed(fieldErrors);
        }
    }

    @Override
    public String toString() {
        return isValid() ? "ValidationResult{valid}" : "ValidationResult{errors=" + fieldErrors + '}';
    }

    public static final class Builder {
        private final Map<String, String> errors = new LinkedHashMap<>();

        /** Records a field error. The first error per field wins. */
        public Builder error(String field, String message) {
            errors.putIfAbsent(field, message);
            return this;
        }

        /** Adds errors only when {@code condition} is true. */
        public Builder errorIf(boolean condition, String field, String message) {
            if (condition) error(field, message);
            return this;
        }

        public boolean hasError(String field) { return errors.containsKey(field); }

        public ValidationResult build() { return new ValidationResult(errors); }
    }
}
