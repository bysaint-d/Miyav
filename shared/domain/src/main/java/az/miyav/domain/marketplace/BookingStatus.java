package az.miyav.domain.marketplace;

import java.util.EnumSet;
import java.util.Set;

/**
 * Marketplace booking state machine. Stored value {@code declined} is the existing sitter status and
 * is read as {@link #REJECTED}. New marketplace rows use {@code rejected}.
 */
public enum BookingStatus {
    DRAFT("draft"),
    PENDING("pending"),
    ACCEPTED("accepted"),
    REJECTED("rejected"),
    AWAITING_PAYMENT("awaiting_payment"),
    PAID("paid"),
    IN_PROGRESS("in_progress"),
    COMPLETED("completed"),
    CANCELLED("cancelled"),
    DISPUTED("disputed"),
    REFUNDED("refunded");

    private final String databaseValue;

    BookingStatus(String databaseValue) {
        this.databaseValue = databaseValue;
    }

    public String databaseValue() {
        return databaseValue;
    }

    public static BookingStatus fromDatabase(String value) {
        if ("declined".equals(value)) {
            return REJECTED;
        }
        for (BookingStatus status : values()) {
            if (status.databaseValue.equals(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown booking status: " + value);
    }

    public boolean canAdvanceTo(BookingStatus next) {
        return allowed(this).contains(next);
    }

    /** Returns the next status, or throws when the transition is not in the machine. */
    public BookingStatus advance(BookingStatus next) {
        if (!canAdvanceTo(next)) {
            throw new IllegalStateException("INVALID_TRANSITION");
        }
        return next;
    }

    public boolean terminal() {
        return this == REJECTED || this == CANCELLED || this == REFUNDED;
    }

    private static Set<BookingStatus> allowed(BookingStatus from) {
        return switch (from) {
            case DRAFT -> EnumSet.of(PENDING, CANCELLED);
            case PENDING -> EnumSet.of(ACCEPTED, REJECTED, CANCELLED);
            case ACCEPTED -> EnumSet.of(AWAITING_PAYMENT, CANCELLED);
            case AWAITING_PAYMENT -> EnumSet.of(PAID, CANCELLED);
            case PAID -> EnumSet.of(IN_PROGRESS, CANCELLED, REFUNDED);
            case IN_PROGRESS -> EnumSet.of(COMPLETED, DISPUTED, CANCELLED);
            case COMPLETED -> EnumSet.of(DISPUTED);
            case DISPUTED -> EnumSet.of(REFUNDED, COMPLETED);
            case REJECTED, CANCELLED, REFUNDED -> EnumSet.noneOf(BookingStatus.class);
        };
    }
}
