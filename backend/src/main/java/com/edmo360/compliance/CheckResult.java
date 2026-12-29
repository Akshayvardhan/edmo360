package com.edmo360.compliance;

/** @param recommendation how to fix the problem; null when the check passed */
public record CheckResult(String code, String label, Status status, String message, String recommendation) {

    /** FAILED blocks approval. WARNING does not. */
    public enum Status { PASSED, WARNING, FAILED }

    static CheckResult passed(String code, String label, String message) {
        return new CheckResult(code, label, Status.PASSED, message, null);
    }

    static CheckResult failed(String code, String label, String message, String recommendation) {
        return new CheckResult(code, label, Status.FAILED, message, recommendation);
    }

    static CheckResult warning(String code, String label, String message, String recommendation) {
        return new CheckResult(code, label, Status.WARNING, message, recommendation);
    }

    public boolean isFailed() {
        return status == Status.FAILED;
    }
}
