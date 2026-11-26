package az.miyav.domain.marketplace;

import java.time.Instant;
import java.util.Objects;

/** Half-open overlap check used before a booking is sent. The database exclusion constraint is the authority. */
public final class BookingWindow {
    private BookingWindow() {
    }

    public static boolean overlaps(Instant start, Instant end, Instant otherStart, Instant otherEnd) {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        Objects.requireNonNull(otherStart, "otherStart");
        Objects.requireNonNull(otherEnd, "otherEnd");
        if (!end.isAfter(start) || !otherEnd.isAfter(otherStart)) {
            throw new IllegalArgumentException("window");
        }
        return start.isBefore(otherEnd) && otherStart.isBefore(end);
    }
}
