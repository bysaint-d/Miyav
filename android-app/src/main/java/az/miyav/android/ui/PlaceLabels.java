package az.miyav.android.ui;

import az.miyav.android.R;
import az.miyav.domain.place.Place;

/** Titles and icons for the four service categories and the older place kinds. */
final class PlaceLabels {
    private PlaceLabels() {
    }

    static int title(Place.Kind kind) {
        return switch (kind) {
            case PET_SHOP -> R.string.places_shops;
            case GROOMING -> R.string.places_kind_grooming;
            case HOTEL -> R.string.places_kind_hotel;
            case HOSPITAL -> R.string.places_kind_hospital;
            case PHARMACY -> R.string.places_kind_pharmacy;
            case TRAINING -> R.string.places_kind_training;
            case TRANSPORT -> R.string.places_kind_transport;
            case VET -> R.string.places_vets;
        };
    }

    static int icon(Place.Kind kind) {
        return switch (kind) {
            case VET, HOSPITAL, PHARMACY -> R.drawable.ic_vet;
            case TRAINING -> R.drawable.ic_person;
            case GROOMING -> R.drawable.ic_star;
            case HOTEL -> R.drawable.ic_heart;
            case TRANSPORT -> R.drawable.ic_location;
            case PET_SHOP -> R.drawable.ic_paw;
        };
    }
}
