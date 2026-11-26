package az.miyav.domain.location;

import java.util.List;

/** Cities a listing, profile or broadcast may name. Order is the picker order. */
public final class Cities {
    public static final List<String> ALL = List.of(
            "Bakı", "Sumqayıt", "Abşeron", "Gəncə", "Mingəçevir", "Şəki", "Quba", "Lənkəran", "Şirvan", "Naxçıvan");

    private Cities() {
    }

    public static boolean supported(String city) {
        return city != null && ALL.contains(city);
    }
}
