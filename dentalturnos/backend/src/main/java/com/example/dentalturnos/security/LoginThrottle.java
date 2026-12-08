package com.example.dentalturnos.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Limits password guessing: five attempts per account and address, and twenty per address, every fifteen minutes.
 * The account limit includes the address, so someone guessing from elsewhere cannot lock the owner out.
 * The counts live in memory: they are lost on restart and are not shared between several copies of the API.
 */
@Component
public class LoginThrottle {

    public static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int PER_ACCOUNT = 5;
    private static final int PER_ADDRESS = 20;
    private static final int CLEANUP_ABOVE = 10_000;

    private record Count(int attempts, Instant until) {}

    private final ConcurrentHashMap<String, Count> counts = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginThrottle(Clock clock) {
        this.clock = clock;
    }

    /**
     * Counts one attempt BEFORE the password is checked, so that simultaneous requests cannot all slip through.
     *
     * @return false when the attempt must be refused without looking at the password.
     */
    public boolean tryAttempt(String login, String address) {
        if (counts.size() > CLEANUP_ABOVE) {
            counts.values().removeIf(count -> !clock.instant().isBefore(count.until()));
        }
        // The address goes first: a blocked address does not get to create new account entries.
        return add(address, PER_ADDRESS) && add(accountKey(login, address), PER_ACCOUNT);
    }

    /** A correct password forgets the account's mistakes and gives the address its attempt back. */
    public void succeeded(String login, String address) {
        counts.remove(accountKey(login, address));
        counts.computeIfPresent(address, (key, count) -> new Count(count.attempts() - 1, count.until()));
    }

    private boolean add(String key, int limit) {
        Instant now = clock.instant();
        Count updated = counts.compute(key, (ignored, count) ->
            count == null || !now.isBefore(count.until())
                ? new Count(1, now.plus(WINDOW))
                : new Count(Math.min(count.attempts() + 1, limit + 1), count.until())
        );
        return updated.attempts() <= limit;
    }

    private static String accountKey(String login, String address) {
        return login.toLowerCase(Locale.ROOT) + '|' + address;
    }
}
