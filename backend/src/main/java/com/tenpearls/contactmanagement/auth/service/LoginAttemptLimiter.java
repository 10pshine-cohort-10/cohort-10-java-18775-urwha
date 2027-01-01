package com.tenpearls.contactmanagement.auth.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import com.tenpearls.contactmanagement.common.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Brute-force guard for login. Each attempt is counted before the password is checked and the count
 * is cleared on success, so parallel requests can't get past the limit. After {@value #MAX_FAILURES}
 * failures, attempts get 429 until {@link #LOCK_DURATION} has passed since the last counted one.
 * Kept in memory, so it is per app instance and resets on restart.
 */
@Component
public class LoginAttemptLimiter {

    static final int MAX_FAILURES = 5;
    static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final Cache<String, Integer> attempts;

    public LoginAttemptLimiter() {
        this(Ticker.systemTicker());
    }

    /** For tests: a fake ticker moves time forward without waiting. */
    public LoginAttemptLimiter(Ticker ticker) {
        attempts = Caffeine.newBuilder()
                .expireAfterWrite(LOCK_DURATION)
                .maximumSize(100_000)
                .ticker(ticker)
                .build();
    }

    /**
     * Counts an attempt, or throws 429 if the limit is reached. A blocked attempt isn't counted,
     * so retrying while blocked doesn't make the block longer.
     */
    public void acquire(String key) {
        Integer count = attempts.getIfPresent(key);
        boolean blocked = count != null && count >= MAX_FAILURES;
        if (blocked || attempts.asMap().merge(key, 1, Integer::sum) > MAX_FAILURES) {
            throw new TooManyRequestsException("Too many failed login attempts. Try again in 15 minutes.");
        }
    }

    /** The attempt succeeded: forget earlier failures. */
    public void reset(String key) {
        attempts.invalidate(key);
    }
}
