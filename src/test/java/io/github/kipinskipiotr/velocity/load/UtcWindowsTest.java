package io.github.kipinskipiotr.velocity.load;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class UtcWindowsTest {

    @Test
    void dayEndsAtMidnightUtc() {
        UtcWindows windows = UtcWindows.of(Instant.parse("2000-01-05T23:59:59Z"));

        assertThat(windows.dayStart()).isEqualTo("2000-01-05T00:00:00Z");
        assertThat(windows.dayEnd()).isEqualTo("2000-01-06T00:00:00Z");
    }

    @Test
    void midnightBelongsToTheNewDay() {
        UtcWindows windows = UtcWindows.of(Instant.parse("2000-01-06T00:00:00Z"));

        assertThat(windows.dayStart()).isEqualTo("2000-01-06T00:00:00Z");
    }

    @Test
    void sundayBelongsToTheWeekThatStartedOnMonday() {
        UtcWindows windows = UtcWindows.of(Instant.parse("2000-01-09T23:59:59Z"));

        assertThat(windows.weekStart()).isEqualTo("2000-01-03T00:00:00Z");
        assertThat(windows.weekEnd()).isEqualTo("2000-01-10T00:00:00Z");
    }

    @Test
    void mondayMidnightStartsANewWeek() {
        UtcWindows windows = UtcWindows.of(Instant.parse("2000-01-10T00:00:00Z"));

        assertThat(windows.weekStart()).isEqualTo("2000-01-10T00:00:00Z");
    }

    @Test
    void weekSpansYearBoundary() {
        UtcWindows windows = UtcWindows.of(Instant.parse("2000-01-01T12:00:00Z"));

        assertThat(windows.weekStart()).isEqualTo("1999-12-27T00:00:00Z");
        assertThat(windows.weekEnd()).isEqualTo("2000-01-03T00:00:00Z");
    }
}
