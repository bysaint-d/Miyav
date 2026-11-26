package az.miyav.demo;

import az.miyav.domain.marketplace.BookingStatus;
import az.miyav.domain.marketplace.CommissionSchedule;
import az.miyav.domain.pet.PetFactory;
import az.miyav.domain.pet.PetGender;
import az.miyav.domain.pet.PetSpecies;
import az.miyav.domain.pet.PetStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AndroidDomainDemoTest {
    @Test
    void demoUsesTheAndroidDomainTypes() {
        var dog = PetFactory.create(PetSpecies.DOG, UUID.randomUUID(), UUID.randomUUID(), "Boncuk", "Labrador", 24,
                PetGender.MALE, "Bakı", "A calm dog who likes long walks in the park.", PetStatus.PUBLISHED,
                List.of("boncuk.jpg"));
        var quote = new CommissionSchedule(List.of(
                new CommissionSchedule.Rule(CommissionSchedule.Source.GLOBAL, null, null, 1000, BigDecimal.ZERO, true)))
                .quote(new BigDecimal("30"), "walking", null);
        assertEquals(PetSpecies.DOG, dog.species());
        assertEquals(new BigDecimal("3.00"), quote.platformAmount());
        assertEquals(new BigDecimal("27.00"), quote.providerAmount());
        assertEquals(BookingStatus.PAID, BookingStatus.AWAITING_PAYMENT.advance(BookingStatus.PAID));
        assertTrue(dog instanceof az.miyav.domain.pet.Dog);
    }
}
