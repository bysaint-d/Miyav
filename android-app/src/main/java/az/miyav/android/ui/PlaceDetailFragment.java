package az.miyav.android.ui;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import az.miyav.android.R;
import az.miyav.android.databinding.FragmentPlaceDetailBinding;
import az.miyav.domain.location.ListingLocation;
import az.miyav.domain.place.Place;

import java.util.UUID;

/** One clinic, shop, groomer or trainer, with a map of its own coordinates. */
public class PlaceDetailFragment extends Fragment {
    private static final String TAG = "PlaceDetail";
    private FragmentPlaceDetailBinding binding;
    private Place place;
    private boolean full;
    private boolean previewReady;
    private boolean fullReady;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPlaceDetailBinding.inflate(inflater, container, false);
        binding.toolbar.setNavigationOnClickListener(view -> {
            if (full) {
                showFull(false);
            } else {
                Ui.nav(this).popBackStack();
            }
        });
        binding.fullMapButton.setOnClickListener(view -> showFull(true));
        binding.directionsButton.setOnClickListener(view -> directions());
        binding.fullDirectionsButton.setOnClickListener(view -> directions());
        States.loading(binding.state);
        load();
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding == null) {
            return;
        }
        if (full && fullReady) {
            binding.fullMap.onResume();
        } else if (previewReady) {
            binding.mapPreview.onResume();
        }
    }

    @Override
    public void onPause() {
        if (binding != null) {
            if (previewReady) {
                binding.mapPreview.onPause();
            }
            if (fullReady) {
                binding.fullMap.onPause();
            }
        }
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        if (previewReady) {
            binding.mapPreview.onDetach();
        }
        if (fullReady) {
            binding.fullMap.onDetach();
        }
        previewReady = false;
        fullReady = false;
        binding = null;
        super.onDestroyView();
    }

    private void load() {
        String id = requireArguments().getString("placeId");
        Place.Kind kind = Place.Kind.fromDatabase(requireArguments().getString("kind"));
        Ui.run(this, () -> Ui.app(this).places().find(kind, UUID.fromString(id)), found -> {
            if (binding == null) {
                return;
            }
            place = found.orElse(null);
            if (place == null) {
                States.message(binding.state, R.string.empty_neutral, null);
                return;
            }
            States.hide(binding.state);
            bind(place);
        }, code -> {
            Log.w(TAG, code);
            if (binding != null) {
                States.message(binding.state, R.string.error_generic, this::load);
            }
        });
    }

    private void bind(Place place) {
        binding.toolbar.setTitle(place.name());
        binding.iconView.setImageResource(PlaceLabels.icon(place.kind()));
        binding.nameView.setText(place.name());
        binding.kindView.setText(PlaceLabels.title(place.kind()));
        binding.descriptionView.setText(place.description().orElse(""));
        binding.descriptionView.setVisibility(place.description().isPresent() ? View.VISIBLE : View.GONE);
        binding.addressView.setText(place.address().orElse(""));
        binding.addressView.setVisibility(place.address().isPresent() ? View.VISIBLE : View.GONE);
        if (place.open24h()) {
            binding.hoursView.setText(R.string.places_open_24h);
            binding.hoursView.setVisibility(View.VISIBLE);
        } else if (place.openingHours().isPresent()) {
            binding.hoursView.setText(getString(R.string.places_hours, Labels.hours(requireContext(), place.openingHours().get())));
            binding.hoursView.setVisibility(View.VISIBLE);
        } else {
            binding.hoursView.setVisibility(View.GONE);
        }
        boolean located = ListingLocation.inArea(place.latitude(), place.longitude());
        binding.mapSection.setVisibility(located ? View.VISIBLE : View.GONE);
        if (located) {
            showMarker(binding.mapPreview, false);
            previewReady = true;
            binding.mapPreview.onResume();
        }
        binding.callButton.setVisibility(place.phone().isPresent() ? View.VISIBLE : View.GONE);
        place.phone().ifPresent(phone -> binding.callButton.setOnClickListener(view -> Contact.dial(requireContext(), phone)));
        binding.whatsappButton.setVisibility(place.whatsapp().isPresent() ? View.VISIBLE : View.GONE);
        place.whatsapp().ifPresent(digits -> binding.whatsappButton.setOnClickListener(view ->
                Contact.whatsApp(requireContext(), digits, getString(R.string.places_whatsapp_message))));
        binding.websiteButton.setVisibility(place.website().isPresent() ? View.VISIBLE : View.GONE);
        place.website().ifPresent(url -> binding.websiteButton.setOnClickListener(view -> Contact.web(requireContext(), url)));
    }

    private void showFull(boolean open) {
        if (binding == null || place == null || !ListingLocation.inArea(place.latitude(), place.longitude())) {
            return;
        }
        full = open;
        binding.details.setVisibility(open ? View.GONE : View.VISIBLE);
        binding.fullMapPane.setVisibility(open ? View.VISIBLE : View.GONE);
        if (open) {
            if (!fullReady) {
                showMarker(binding.fullMap, true);
                fullReady = true;
            }
            binding.fullMap.onResume();
        }
    }

    /** Marker is the provider, never the device. */
    private void showMarker(MapView map, boolean interactive) {
        MapSupport.style(map, interactive);
        map.getOverlays().clear();
        GeoPoint point = new GeoPoint(place.latitude(), place.longitude());
        Marker marker = new Marker(map);
        marker.setPosition(point);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        marker.setInfoWindow(null);
        marker.setIcon(MapSupport.iconMarker(requireContext(), PlaceLabels.icon(place.kind()),
                requireContext().getColor(R.color.brand_coral),
                requireContext().getColor(R.color.surface),
                requireContext().getColor(R.color.brand_coral), 56));
        map.getOverlays().add(marker);
        map.getController().setZoom(16);
        map.getController().setCenter(point);
        map.invalidate();
    }

    private void directions() {
        if (place != null && ListingLocation.inArea(place.latitude(), place.longitude())) {
            Contact.directions(requireContext(), place.latitude(), place.longitude());
        }
    }
}
