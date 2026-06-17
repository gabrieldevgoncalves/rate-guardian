package com.rateguardian.ratelimit;

public class RateLimitExceededException extends RuntimeException {

    private final String key;
    private final long retryAfterMillis;

    public RateLimitExceededException(String key, long retryAfterMillis) {
        super("Rate limit exceeded for key '" + key + "'");
        this.key = key;
        this.retryAfterMillis = retryAfterMillis;
    }

    public String key() {
        return key;
    }

    public long retryAfterMillis() {
        return retryAfterMillis;
    }
}
