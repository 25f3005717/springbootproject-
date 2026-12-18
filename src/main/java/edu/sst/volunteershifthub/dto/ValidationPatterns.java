package edu.sst.volunteershifthub.dto;

final class ValidationPatterns {

    /** At least one non-whitespace character. Used by PATCH DTOs, where null means "not supplied". */
    static final String NON_BLANK = "(?s).*\\S.*";

    private ValidationPatterns() {
    }
}
