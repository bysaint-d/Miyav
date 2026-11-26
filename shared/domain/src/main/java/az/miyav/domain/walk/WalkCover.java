package az.miyav.domain.walk;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Amount the owner pays MIYAV for an agreed walk. The walker is paid later, minus 10%. */
public final class WalkCover {
    private WalkCover() {
    }

    public static BigDecimal due(BigDecimal walkTotal) {
        if (walkTotal == null || walkTotal.signum() <= 0) {
            throw new IllegalArgumentException("walk total");
        }
        return walkTotal.setScale(2, RoundingMode.HALF_UP);
    }
}
