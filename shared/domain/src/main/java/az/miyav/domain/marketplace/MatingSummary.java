package az.miyav.domain.marketplace;

import az.miyav.domain.pet.PetSpecies;

import java.util.UUID;

/** A mating listing as shown in search. Health text is owner-supplied, not a certificate. */
public final class MatingSummary {
    private final UUID id;
    private final String petName;
    private final String breed;
    private final PetSpecies species;
    private final int ageMonths;
    private final String city;
    private final boolean available;

    public MatingSummary(UUID id, String petName, String breed, PetSpecies species, int ageMonths, String city, boolean available) {
        this.id = id;
        this.petName = petName;
        this.breed = breed;
        this.species = species;
        this.ageMonths = ageMonths;
        this.city = city;
        this.available = available;
    }

    public UUID id() {
        return id;
    }

    public String petName() {
        return petName;
    }

    public String breed() {
        return breed;
    }

    public PetSpecies species() {
        return species;
    }

    public int ageMonths() {
        return ageMonths;
    }

    public String city() {
        return city;
    }

    public boolean available() {
        return available;
    }
}
