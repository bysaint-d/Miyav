package az.miyav.domain.walk;

import java.math.BigDecimal;
import java.util.UUID;

/** One owner payment-and-cover request waiting for an administrator to mark the transfer received. */
public record WalkCoverRequest(
        UUID id,
        UUID listingId,
        String petName,
        BigDecimal walkTotal,
        BigDecimal coverFee,
        String method,
        String status) {
}
