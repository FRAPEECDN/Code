package com.fp.resilientrest.exception;

public class UpstreamFailureException extends RuntimeException {
    private final boolean retryable;
    private final boolean timedOut;

    public UpstreamFailureException(String message, boolean retryable, boolean timedOut, Throwable cause) {
        super(message, cause);
        this.retryable = retryable;
        this.timedOut = timedOut;
    }

    public boolean isRetryable() {
        return retryable;
    }

    public boolean isTimedOut() {
        return timedOut;
    }
}
