package com.edmo360.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** The application's clock. The demo seeder can move it back to give sample activity realistic dates. */
@Component
public class TimeSource {

    private final ThreadLocal<Duration> offset = ThreadLocal.withInitial(() -> Duration.ZERO);
    private final ZoneId institutionZone;

    public TimeSource(@Value("${edmo.institution-zone}") ZoneId institutionZone) {
        this.institutionZone = institutionZone;
    }

    /** Microseconds, because that is the precision PostgreSQL keeps. */
    public Instant now() {
        return Instant.now().plus(offset.get()).truncatedTo(ChronoUnit.MICROS);
    }

    /** Today's date at the university, which is what event dates are compared with. */
    public LocalDate today() {
        return LocalDate.now(institutionZone);
    }

    public void runAt(Duration ago, Runnable action) {
        offset.set(ago.negated());
        try {
            action.run();
        } finally {
            offset.remove();
        }
    }
}
