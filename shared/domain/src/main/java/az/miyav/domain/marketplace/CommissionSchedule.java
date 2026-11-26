package az.miyav.domain.marketplace;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Commission comes only from these rules. Callers pass the schedule they loaded; this class does not
 * keep a default percentage.
 */
public final class CommissionSchedule {
    public enum Source {
        PROMOTION, PROVIDER, CATEGORY, GLOBAL
    }

    public static final class Rule {
        private final Source source;
        private final String category;
        private final UUID providerId;
        private final int rateBps;
        private final BigDecimal fixedFee;
        private final boolean active;

        public Rule(Source source, String category, UUID providerId, int rateBps, BigDecimal fixedFee, boolean active) {
            this.source = Objects.requireNonNull(source, "source");
            if (rateBps < 0 || rateBps > 10_000) {
                throw new IllegalArgumentException("rateBps");
            }
            this.category = category;
            this.providerId = providerId;
            this.rateBps = rateBps;
            this.fixedFee = fixedFee == null ? BigDecimal.ZERO : fixedFee;
            if (this.fixedFee.signum() < 0) {
                throw new IllegalArgumentException("fixedFee");
            }
            this.active = active;
        }

        public Source source() {
            return source;
        }

        public String category() {
            return category;
        }

        public UUID providerId() {
            return providerId;
        }

        public int rateBps() {
            return rateBps;
        }

        public BigDecimal fixedFee() {
            return fixedFee;
        }

        public boolean active() {
            return active;
        }
    }

    private final List<Rule> rules;

    public CommissionSchedule(List<Rule> rules) {
        this.rules = List.copyOf(rules == null ? List.of() : rules);
        if (global() == null) {
            throw new IllegalArgumentException("A global commission rule is required");
        }
    }

    public MoneyQuote quote(BigDecimal price, String category, UUID providerId) {
        if (price == null || price.signum() < 0) {
            throw new IllegalArgumentException("price");
        }
        Rule match = match(category, providerId);
        BigDecimal rate = BigDecimal.valueOf(match.rateBps).movePointLeft(4);
        BigDecimal variable = price.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal platform = variable.add(match.fixedFee).setScale(2, RoundingMode.HALF_UP);
        if (platform.compareTo(price) > 0) {
            platform = price.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal providerAmount = price.setScale(2, RoundingMode.HALF_UP).subtract(platform);
        return new MoneyQuote(price.setScale(2, RoundingMode.HALF_UP), match.rateBps(), match.fixedFee(),
                platform, providerAmount, "AZN", match.source());
    }

    public Rule global() {
        Rule found = null;
        for (Rule rule : rules) {
            if (rule.active && rule.source == Source.GLOBAL) {
                found = rule;
            }
        }
        return found;
    }

    private Rule match(String category, UUID providerId) {
        Rule promotion = null;
        Rule provider = null;
        Rule byCategory = null;
        for (Rule rule : rules) {
            if (!rule.active) {
                continue;
            }
            if (rule.source == Source.PROMOTION && category != null && category.equals(rule.category)) {
                promotion = rule;
            } else if (rule.source == Source.PROVIDER && providerId != null && providerId.equals(rule.providerId)) {
                provider = rule;
            } else if (rule.source == Source.CATEGORY && category != null && category.equals(rule.category)) {
                byCategory = rule;
            }
        }
        if (promotion != null) {
            return promotion;
        }
        if (provider != null) {
            return provider;
        }
        if (byCategory != null) {
            return byCategory;
        }
        return global();
    }

    public List<Rule> rules() {
        return new ArrayList<>(rules);
    }
}
