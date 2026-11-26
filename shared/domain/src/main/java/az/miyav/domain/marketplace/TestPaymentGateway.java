package az.miyav.domain.marketplace;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * Development payment simulator. It records a test charge and never talks to a bank or stores a card.
 * A result from this class is not a successful real payment.
 */
public final class TestPaymentGateway {
    public static final String PROVIDER = "test";
    public static final String ENVIRONMENT = "test";

    public record Charge(UUID bookingId, BigDecimal amount, String currency, String provider, String environment) {
        public Charge {
            Objects.requireNonNull(bookingId, "bookingId");
            if (amount == null || amount.signum() <= 0) {
                throw new IllegalArgumentException("amount");
            }
            if (!PROVIDER.equals(provider) || !ENVIRONMENT.equals(environment)) {
                throw new IllegalArgumentException("test environment only");
            }
            currency = currency == null ? "AZN" : currency;
        }

        public boolean simulated() {
            return true;
        }
    }

    public Charge charge(UUID bookingId, BigDecimal amount) {
        return new Charge(bookingId, amount, "AZN", PROVIDER, ENVIRONMENT);
    }
}
