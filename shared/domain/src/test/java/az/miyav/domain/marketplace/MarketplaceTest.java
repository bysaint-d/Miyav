package az.miyav.domain.marketplace;

import az.miyav.common.error.ValidationException;
import az.miyav.domain.pet.PetGender;
import az.miyav.domain.pet.PetSpecies;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarketplaceTest {
    @Test
    void examplePriceUsesTheSuppliedRate() {
        CommissionSchedule schedule = schedule(1000, null, null, null);
        MoneyQuote quote = schedule.quote(new BigDecimal("30"), "walking", null);
        assertEquals(new BigDecimal("3.00"), quote.platformAmount());
        assertEquals(new BigDecimal("27.00"), quote.providerAmount());
        assertEquals(CommissionSchedule.Source.GLOBAL, quote.source());
        assertEquals(1000, quote.rateBps());
    }

    @Test
    void narrowerRulesOverrideTheGlobalRate() {
        UUID provider = UUID.randomUUID();
        CommissionSchedule schedule = new CommissionSchedule(List.of(
                global(1000),
                new CommissionSchedule.Rule(CommissionSchedule.Source.CATEGORY, "grooming", null, 1500, BigDecimal.ZERO, true),
                new CommissionSchedule.Rule(CommissionSchedule.Source.PROVIDER, null, provider, 500, BigDecimal.ZERO, true)));
        assertEquals(CommissionSchedule.Source.CATEGORY, schedule.quote(new BigDecimal("30"), "grooming", null).source());
        assertEquals(new BigDecimal("4.50"), schedule.quote(new BigDecimal("30"), "grooming", null).platformAmount());
        assertEquals(CommissionSchedule.Source.PROVIDER, schedule.quote(new BigDecimal("30"), "grooming", provider).source());
        assertEquals(new BigDecimal("1.50"), schedule.quote(new BigDecimal("30"), "grooming", provider).platformAmount());
        MoneyQuote promo = new CommissionSchedule(List.of(
                global(1000),
                new CommissionSchedule.Rule(CommissionSchedule.Source.PROMOTION, "walking", null, 0, BigDecimal.ONE, true)
        )).quote(new BigDecimal("30"), "walking", null);
        assertEquals(CommissionSchedule.Source.PROMOTION, promo.source());
        assertEquals(new BigDecimal("1.00"), promo.platformAmount());
        assertEquals(new BigDecimal("29.00"), promo.providerAmount());
    }

    @Test
    void bookingStatusRejectsInvalidMoves() {
        assertEquals(BookingStatus.ACCEPTED, BookingStatus.PENDING.advance(BookingStatus.ACCEPTED));
        assertThrows(IllegalStateException.class, () -> BookingStatus.PENDING.advance(BookingStatus.PAID));
        assertThrows(IllegalStateException.class, () -> BookingStatus.COMPLETED.advance(BookingStatus.CANCELLED));
        assertEquals(BookingStatus.REJECTED, BookingStatus.fromDatabase("declined"));
        assertTrue(BookingStatus.REFUNDED.terminal());
    }

    @Test
    void windowsOverlapOnlyWhenTheyShareTime() {
        Instant start = Instant.parse("2026-11-26T10:00:00Z");
        Instant end = Instant.parse("2026-11-26T12:00:00Z");
        assertTrue(BookingWindow.overlaps(start, end, start.plusSeconds(3600), end.plusSeconds(3600)));
        assertFalse(BookingWindow.overlaps(start, end, end, end.plusSeconds(3600)));
    }

    @Test
    void testGatewayDoesNotAcceptALiveCharge() {
        TestPaymentGateway gateway = new TestPaymentGateway();
        TestPaymentGateway.Charge charge = gateway.charge(UUID.randomUUID(), new BigDecimal("30.00"));
        assertTrue(charge.simulated());
        assertEquals("test", charge.environment());
        assertThrows(IllegalArgumentException.class, () -> new TestPaymentGateway.Charge(
                UUID.randomUUID(), new BigDecimal("30"), "AZN", "card", "live"));
    }

    @Test
    void matingListingRequiresAPhotoAndDoesNotCertifyHealth() {
        assertTrue(MatingListing.HEALTH_DISCLAIMER.toLowerCase().contains("not certified"));
        assertThrows(ValidationException.class, () -> listing(List.of()));
        MatingListing published = listing(List.of("owner/pet.jpg"));
        assertEquals("Boncuk", published.petName());
    }

    private static MatingListing listing(List<String> photos) {
        return new MatingListing("Boncuk", "Labrador", PetSpecies.DOG, 24, PetGender.MALE,
                new BigDecimal("18"), "Bakı", "owner notes", "", "", "Looking for a suitable partner nearby.",
                true, photos);
    }

    private static CommissionSchedule schedule(int global, Integer category, Integer provider, Integer promotion) {
        UUID providerId = UUID.randomUUID();
        List<CommissionSchedule.Rule> rules = new java.util.ArrayList<>();
        rules.add(global(global));
        if (category != null) {
            rules.add(new CommissionSchedule.Rule(CommissionSchedule.Source.CATEGORY, "grooming", null, category, BigDecimal.ZERO, true));
        }
        if (provider != null) {
            rules.add(new CommissionSchedule.Rule(CommissionSchedule.Source.PROVIDER, null, providerId, provider, BigDecimal.ZERO, true));
        }
        if (promotion != null) {
            rules.add(new CommissionSchedule.Rule(CommissionSchedule.Source.PROMOTION, "walking", null, promotion, BigDecimal.ZERO, true));
        }
        return new CommissionSchedule(rules);
    }

    private static CommissionSchedule.Rule global(int bps) {
        return new CommissionSchedule.Rule(CommissionSchedule.Source.GLOBAL, null, null, bps, BigDecimal.ZERO, true);
    }
}
