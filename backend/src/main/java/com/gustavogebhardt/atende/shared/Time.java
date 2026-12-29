package com.gustavogebhardt.atende.shared;

import java.time.Clock;
import java.time.Instant;

public final class Time {

    private static volatile Clock clock = Clock.systemUTC();

    private Time() {
    }

    public static Instant now() {
        return Instant.now(clock);
    }

    public static void setClock(Clock newClock) {
        clock = newClock;
    }
}
