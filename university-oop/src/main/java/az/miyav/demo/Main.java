package az.miyav.demo;

import az.miyav.domain.marketplace.BookingStatus;
import az.miyav.domain.marketplace.CommissionSchedule;
import az.miyav.domain.marketplace.MatingListing;
import az.miyav.domain.marketplace.MoneyQuote;
import az.miyav.domain.marketplace.TestPaymentGateway;
import az.miyav.domain.pet.Pet;
import az.miyav.domain.pet.PetFactory;
import az.miyav.domain.pet.PetGender;
import az.miyav.domain.pet.PetSpecies;
import az.miyav.domain.pet.PetStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Runs the same domain classes the Android app uses. */
public final class Main {
    public static void main(String[] args) {
        Pet dog = PetFactory.create(PetSpecies.DOG, UUID.randomUUID(), UUID.randomUUID(), "Boncuk", "Labrador", 24,
                PetGender.MALE, "Bakı", "A calm dog who likes long walks in the park.", PetStatus.PUBLISHED,
                List.of("boncuk.jpg"));
        CommissionSchedule schedule = new CommissionSchedule(List.of(
                new CommissionSchedule.Rule(CommissionSchedule.Source.GLOBAL, null, null, 1000, BigDecimal.ZERO, true)));
        MoneyQuote quote = schedule.quote(new BigDecimal("30"), "walking", null);
        BookingStatus paid = BookingStatus.PENDING.advance(BookingStatus.ACCEPTED)
                .advance(BookingStatus.AWAITING_PAYMENT)
                .advance(BookingStatus.PAID);
        TestPaymentGateway.Charge charge = new TestPaymentGateway().charge(UUID.randomUUID(), quote.price());
        MatingListing mating = new MatingListing(dog.name(), dog.breed(), dog.species(), dog.ageMonths(), dog.gender(),
                new BigDecimal("18"), dog.city(), "owner notes", "", "", dog.description(), true, dog.photoPaths());

        System.out.println(dog.species().databaseValue() + " " + dog.name());
        System.out.println(paid.databaseValue() + " " + charge.environment());
        System.out.println("platform " + quote.platformAmount() + " provider " + quote.providerAmount());
        System.out.println(mating.petName() + " — " + MatingListing.HEALTH_DISCLAIMER);
    }

    private Main() {
    }
}
