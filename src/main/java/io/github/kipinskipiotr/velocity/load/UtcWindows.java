package io.github.kipinskipiotr.velocity.load;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;

/** Day and week containing a given instant, as half-open [start, end) ranges. Weeks start on Monday, both in UTC. */
public record UtcWindows(Instant dayStart, Instant dayEnd, Instant weekStart, Instant weekEnd) {

    public static UtcWindows of(Instant time) {
        LocalDate day = LocalDate.ofInstant(time, ZoneOffset.UTC);
        LocalDate monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return new UtcWindows(
                startOf(day),
                startOf(day.plusDays(1)),
                startOf(monday),
                startOf(monday.plusWeeks(1)));
    }

    private static Instant startOf(LocalDate date) {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant();
    }
}
