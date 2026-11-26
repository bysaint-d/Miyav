package az.miyav.domain.marketplace;

import java.math.BigDecimal;
import java.util.Objects;

/** Price split for one booking. Amounts are AZN with two decimal places. */
public final class MoneyQuote {
    private final BigDecimal price;
    private final int rateBps;
    private final BigDecimal fixedFee;
    private final BigDecimal platformAmount;
    private final BigDecimal providerAmount;
    private final String currency;
    private final CommissionSchedule.Source source;

    public MoneyQuote(BigDecimal price, int rateBps, BigDecimal fixedFee, BigDecimal platformAmount,
                      BigDecimal providerAmount, String currency, CommissionSchedule.Source source) {
        this.price = price;
        this.rateBps = rateBps;
        this.fixedFee = fixedFee;
        this.platformAmount = platformAmount;
        this.providerAmount = providerAmount;
        this.currency = Objects.requireNonNull(currency, "currency");
        this.source = Objects.requireNonNull(source, "source");
    }

    public BigDecimal price() {
        return price;
    }

    public int rateBps() {
        return rateBps;
    }

    public BigDecimal fixedFee() {
        return fixedFee;
    }

    public BigDecimal platformAmount() {
        return platformAmount;
    }

    public BigDecimal providerAmount() {
        return providerAmount;
    }

    public String currency() {
        return currency;
    }

    public CommissionSchedule.Source source() {
        return source;
    }
}
