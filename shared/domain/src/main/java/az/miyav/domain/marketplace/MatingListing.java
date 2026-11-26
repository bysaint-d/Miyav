package az.miyav.domain.marketplace;

import az.miyav.common.error.ValidationException;
import az.miyav.domain.pet.PetGender;
import az.miyav.domain.pet.PetSpecies;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Owner-published mating profile. Health and vaccination text is what the owner typed.
 * It is not a veterinary certificate.
 */
public final class MatingListing {
    public static final String HEALTH_DISCLAIMER =
            "Health, vaccination and pedigree notes are supplied by the owner and are not certified veterinary records.";

    private final String petName;
    private final String breed;
    private final PetSpecies species;
    private final int ageMonths;
    private final PetGender sex;
    private final BigDecimal weightKg;
    private final String city;
    private final String healthNotes;
    private final String vaccinationNotes;
    private final String pedigreeNotes;
    private final String description;
    private final boolean available;
    private final List<String> photoPaths;

    public MatingListing(String petName, String breed, PetSpecies species, int ageMonths, PetGender sex,
                         BigDecimal weightKg, String city, String healthNotes, String vaccinationNotes,
                         String pedigreeNotes, String description, boolean available, List<String> photoPaths) {
        this.petName = required(petName, 1, 80);
        this.breed = required(breed, 1, 80);
        this.species = Objects.requireNonNull(species, "species");
        if (ageMonths < 0 || ageMonths > 360) {
            throw new ValidationException("validation.pet");
        }
        this.ageMonths = ageMonths;
        if (sex != PetGender.MALE && sex != PetGender.FEMALE) {
            throw new ValidationException("validation.pet");
        }
        this.sex = sex;
        if (weightKg == null || weightKg.signum() <= 0 || weightKg.compareTo(new BigDecimal("200")) > 0) {
            throw new ValidationException("validation.pet");
        }
        this.weightKg = weightKg;
        this.city = required(city, 1, 40);
        this.healthNotes = optional(healthNotes, 1000);
        this.vaccinationNotes = optional(vaccinationNotes, 1000);
        this.pedigreeNotes = optional(pedigreeNotes, 1000);
        this.description = required(description, 10, 2000);
        this.available = available;
        if (photoPaths == null || photoPaths.isEmpty() || photoPaths.size() > 5) {
            throw new ValidationException("validation.pet");
        }
        this.photoPaths = List.copyOf(new ArrayList<>(photoPaths));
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

    public PetGender sex() {
        return sex;
    }

    public BigDecimal weightKg() {
        return weightKg;
    }

    public String city() {
        return city;
    }

    public String healthNotes() {
        return healthNotes;
    }

    public String vaccinationNotes() {
        return vaccinationNotes;
    }

    public String pedigreeNotes() {
        return pedigreeNotes;
    }

    public String description() {
        return description;
    }

    public boolean available() {
        return available;
    }

    public List<String> photoPaths() {
        return photoPaths;
    }

    private static String required(String value, int min, int max) {
        String text = value == null ? "" : value.trim();
        if (text.length() < min || text.length() > max) {
            throw new ValidationException("validation.pet");
        }
        return text;
    }

    private static String optional(String value, int max) {
        String text = value == null ? "" : value.trim();
        if (text.length() > max) {
            throw new ValidationException("validation.pet");
        }
        return text;
    }
}
