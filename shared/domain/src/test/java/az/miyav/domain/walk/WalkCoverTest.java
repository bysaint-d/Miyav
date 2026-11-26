package az.miyav.domain.walk;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WalkCoverTest {
    @Test
    void ownerPaysTheAgreedTotal() {
        assertEquals(new BigDecimal("12.00"), WalkCover.due(new BigDecimal("12")));
    }

    @Test
    void rejectsAZeroWalk() {
        assertThrows(IllegalArgumentException.class, () -> WalkCover.due(BigDecimal.ZERO));
    }
}
