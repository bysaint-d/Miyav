package az.miyav.domain.walk;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Public profile figures from completed walks: average owner stars and how many walks this member finished as walker.
 * A missing average or a zero count means that figure must stay hidden.
 */
public final class MemberStats {
    private final UUID userId;
    private final BigDecimal average;
    private final int ratings;
    private final int completed;

    public MemberStats(UUID userId, BigDecimal average, int ratings, int completed) {
        this.userId = Objects.requireNonNull(userId, "userId");
        this.average = average == null ? null : average.setScale(1, RoundingMode.HALF_UP);
        this.ratings = Math.max(0, ratings);
        this.completed = Math.max(0, completed);
    }

    public UUID userId() {
        return userId;
    }

    /** Present only when at least one owner left 1–5 stars. */
    public Optional<BigDecimal> average() {
        return ratings > 0 && average != null ? Optional.of(average) : Optional.empty();
    }

    public int ratings() {
        return ratings;
    }

    public int completed() {
        return completed;
    }

    public boolean showRating() {
        return average().isPresent();
    }

    public boolean showCompleted() {
        return completed > 0;
    }
}
