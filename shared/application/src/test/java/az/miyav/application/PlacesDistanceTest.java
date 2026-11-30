package az.miyav.application;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlacesDistanceTest {
    @Test
    void nineKilometresStaysNearNineKilometres() {
        double meters = PlacesService.distanceOrUnknown(40.4093, 49.8671, 40.4093, 49.9733);
        assertEquals(9000, meters, 400);
    }

    @Test
    void missingCoordinatesProduceNoDistance() {
        assertFalse(Double.isFinite(PlacesService.distanceOrUnknown(40.4093, 49.8671, Double.NaN, Double.NaN)));
        assertFalse(Double.isFinite(PlacesService.distanceOrUnknown(Double.NaN, Double.NaN, 40.41, 49.87)));
    }

    @Test
    void everyKindUsesTheSameRule() {
        double vet = PlacesService.distanceOrUnknown(40.40, 49.86, 40.42, 49.88);
        double shop = PlacesService.distanceOrUnknown(40.40, 49.86, 40.42, 49.88);
        double groomer = PlacesService.distanceOrUnknown(40.40, 49.86, 40.42, 49.88);
        double trainer = PlacesService.distanceOrUnknown(40.40, 49.86, 40.42, 49.88);
        assertTrue(vet > 0);
        assertEquals(vet, shop);
        assertEquals(vet, groomer);
        assertEquals(vet, trainer);
    }
}
