package az.miyav.domain.walk;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberStatsTest {
    @Test
    void hidesRatingAndJobsWhenNothingWasRecorded() {
        MemberStats empty = new MemberStats(UUID.randomUUID(), null, 0, 0);
        assertFalse(empty.showRating());
        assertFalse(empty.showCompleted());
    }

    @Test
    void showsARealAverageAndARealCompletedCount() {
        MemberStats stats = new MemberStats(UUID.randomUUID(), new BigDecimal("4.75"), 2, 3);
        assertTrue(stats.showRating());
        assertEquals(new BigDecimal("4.8"), stats.average().orElseThrow());
        assertTrue(stats.showCompleted());
        assertEquals(3, stats.completed());
    }

    @Test
    void doesNotTreatAZeroRatingAsAScore() {
        MemberStats stats = new MemberStats(UUID.randomUUID(), BigDecimal.ZERO, 0, 0);
        assertFalse(stats.showRating());
    }
}
