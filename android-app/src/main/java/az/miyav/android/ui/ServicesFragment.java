package az.miyav.android.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import az.miyav.android.databinding.FragmentServicesBinding;
import az.miyav.android.databinding.ItemServiceCategoryBinding;
import az.miyav.domain.place.Place;

/** Service directory. Each category opens the existing places list for that kind. */
public class ServicesFragment extends Fragment {
    private FragmentServicesBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentServicesBinding.inflate(inflater, container, false);
        bind(binding.serviceVet, Place.Kind.VET);
        bind(binding.serviceShop, Place.Kind.PET_SHOP);
        bind(binding.serviceGrooming, Place.Kind.GROOMING);
        bind(binding.serviceTraining, Place.Kind.TRAINING);
        square();
        getChildFragmentManager().addOnBackStackChangedListener(this::sync);
        sync();
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getParentFragment() instanceof HomeFragment home) {
            Place.Kind pending = home.takePendingService();
            if (pending != null) {
                open(pending);
            }
        }
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    boolean open(Place.Kind kind) {
        if (!isAdded() || binding == null) {
            return false;
        }
        var tabs = getChildFragmentManager();
        if (tabs.getBackStackEntryCount() > 0) {
            tabs.popBackStackImmediate();
        }
        tabs.beginTransaction()
                .replace(binding.serviceHost.getId(), PlacesFragment.forKind(kind))
                .addToBackStack("place")
                .commit();
        return true;
    }

    void closeListing() {
        if (isAdded() && getChildFragmentManager().getBackStackEntryCount() > 0) {
            getChildFragmentManager().popBackStack();
        }
    }

    private void square() {
        View first = binding.serviceVet.getRoot();
        first.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                if (binding == null) {
                    first.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    return;
                }
                int width = first.getWidth();
                if (width <= 0) {
                    return;
                }
                first.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                for (ItemServiceCategoryBinding card : new ItemServiceCategoryBinding[]{
                        binding.serviceVet, binding.serviceShop, binding.serviceGrooming, binding.serviceTraining
                }) {
                    View root = card.getRoot();
                    int side = Math.max(width, root.getMeasuredHeight());
                    ViewGroup.LayoutParams params = root.getLayoutParams();
                    if (params.height != side) {
                        params.height = side;
                        root.setLayoutParams(params);
                    }
                }
            }
        });
    }

    private void bind(ItemServiceCategoryBinding card, Place.Kind kind) {
        card.iconView.setImageResource(PlaceLabels.icon(kind));
        card.titleView.setText(PlaceLabels.title(kind));
        card.getRoot().setOnClickListener(view -> open(kind));
    }

    private void sync() {
        if (binding == null) {
            return;
        }
        boolean listing = getChildFragmentManager().getBackStackEntryCount() > 0;
        binding.directory.setVisibility(listing ? View.GONE : View.VISIBLE);
        binding.serviceHost.setVisibility(listing ? View.VISIBLE : View.GONE);
    }
}
