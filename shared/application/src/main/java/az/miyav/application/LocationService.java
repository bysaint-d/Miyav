package az.miyav.application;

import az.miyav.common.error.ValidationException;
import az.miyav.domain.location.GeoPoint;

public final class LocationService {
    private static final CityCenter[] CITIES = {
            new CityCenter("Bakı", 40.41, 49.87),
            new CityCenter("Sumqayıt", 40.59, 49.67),
            new CityCenter("Abşeron", 40.45, 49.75),
            new CityCenter("Gəncə", 40.68, 46.36),
            new CityCenter("Mingəçevir", 40.77, 47.05),
            new CityCenter("Şəki", 41.19, 47.17),
            new CityCenter("Quba", 41.36, 48.51),
            new CityCenter("Lənkəran", 38.75, 48.85),
            new CityCenter("Şirvan", 39.93, 48.92),
            new CityCenter("Naxçıvan", 39.21, 45.41)
    };

    public GeoPoint approximate(double latitude, double longitude) {
        if (latitude < 38 || latitude > 42 || longitude < 44 || longitude > 51) {
            throw new ValidationException("location.out_of_area");
        }
        return new GeoPoint(round(latitude), round(longitude));
    }

    public String nearestCity(double latitude, double longitude) {
        GeoPoint point = approximate(latitude, longitude);
        CityCenter nearest = CITIES[0];
        double best = distance(point, nearest);
        for (int i = 1; i < CITIES.length; i++) {
            double candidate = distance(point, CITIES[i]);
            if (candidate < best) {
                best = candidate;
                nearest = CITIES[i];
            }
        }
        return nearest.name;
    }

    private static double distance(GeoPoint point, CityCenter city) {
        double lat = point.latitude() - city.latitude;
        double lng = point.longitude() - city.longitude;
        return lat * lat + lng * lng;
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private record CityCenter(String name, double latitude, double longitude) {
    }
}
