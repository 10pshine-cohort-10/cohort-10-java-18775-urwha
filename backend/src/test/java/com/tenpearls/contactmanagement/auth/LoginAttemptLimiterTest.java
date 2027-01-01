package com.tenpearls.contactmanagement.auth;

import com.tenpearls.contactmanagement.auth.service.LoginAttemptLimiter;
import com.tenpearls.contactmanagement.common.exception.TooManyRequestsException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptLimiterTest {

    private static final String KEY = "id:1";

    private final AtomicLong nanos = new AtomicLong();
    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(nanos::get);

    @Test
    void allowsFiveAttemptsAndBlocksTheSixth() {
        attempt(5);

        assertThatThrownBy(() -> limiter.acquire(KEY))
                .isInstanceOf(TooManyRequestsException.class)
                .hasMessage("Too many failed login attempts. Try again in 15 minutes.");
        assertThatCode(() -> limiter.acquire("id:2")).doesNotThrowAnyException();
    }

    /** Requests that were all let in before any of them failed still count against the limit. */
    @Test
    void attemptIsCountedBeforeThePasswordIsChecked() {
        attempt(4);
        limiter.acquire(KEY); // in flight, password not checked yet

        assertThatThrownBy(() -> limiter.acquire(KEY)).isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    void blockEndsFifteenMinutesAfterTheLastCountedAttempt() {
        attempt(5);

        advance(Duration.ofMinutes(14));
        assertThatThrownBy(() -> limiter.acquire(KEY)).isInstanceOf(TooManyRequestsException.class);

        advance(Duration.ofMinutes(1)); // the blocked try above did not extend the block
        assertThatCode(() -> limiter.acquire(KEY)).doesNotThrowAnyException();
    }

    @Test
    void successfulLoginClearsTheCount() {
        attempt(4);
        limiter.reset(KEY);
        attempt(5);

        assertThatThrownBy(() -> limiter.acquire(KEY)).isInstanceOf(TooManyRequestsException.class);
    }

    private void attempt(int times) {
        IntStream.range(0, times).forEach(i -> limiter.acquire(KEY));
    }

    private void advance(Duration duration) {
        nanos.addAndGet(duration.toNanos());
    }
}
