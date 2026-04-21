package com.junit.toggleaware.exec;

import java.util.Objects;
import java.util.Optional;

public record TestExecutionDetails(
    String uniqueId,
    String displayName,
    TestExecutionStatus status,
    long durationMillis,
    String failureMessage
) {
    public TestExecutionDetails {
        Objects.requireNonNull(uniqueId, "uniqueId must not be null");
        Objects.requireNonNull(displayName, "displayName must not be null");
        Objects.requireNonNull(status, "status must not be null");
    }

    public Optional<String> optionalFailureMessage() {
        return Optional.ofNullable(failureMessage);
    }
}
