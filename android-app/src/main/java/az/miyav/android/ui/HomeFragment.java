package az.miyav.android.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.Lifecycle;

import az.miyav.android.MiyavApplication;
import az.miyav.android.R;
import az.miyav.android.databinding.FragmentHomeBinding;
import az.miyav.domain.auth.AuthState;
import az.miyav.domain.auth.PendingAction;
import az.miyav.domain.auth.ProtectedAction;
import az.miyav.domain.place.Place;

import java.util.Optional;
import java.util.UUID;

/**
 * Home with the bottom navigation. Guests see the full Discover experience; account-only tabs show a
 * gentle sign-in card instead of a wall. After sign-in, the tab re-renders and any pending action resumes.
 */
public class HomeFragment extends Fragment {
    private static final String STATE_TAB = "selected_tab";
    private static final String TAB_TAG = "tab:";
    private FragmentHomeBinding binding;
    private Boolean renderedSignedIn;
    private int selectedTab = R.id.tab_listings;
    private Place.Kind pendingService;
    private final androidx.activity.result.ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    az.miyav.android.sync.NotificationPollWorker.schedule(requireContext());
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        // The fragment owns the selected tab: the bar's own state restore runs after onCreateView and
        // would otherwise highlight a different tab than the one shown (for example after a language change).
        binding.bottomNav.setSaveEnabled(false);
        if (savedInstanceState != null) {
            selectedTab = savedInstanceState.getInt(STATE_TAB, R.id.tab_listings);
        }
        binding.bottomNav.setSelectedItemId(selectedTab);
        binding.bottomNav.setOnItemSelectedListener(item -> {
            selectedTab = item.getItemId();
            show(item.getItemId());
            highlightWalk(item.getItemId() == R.id.tab_walk);
            return true;
        });
        binding.bottomNav.setOnItemReselectedListener(item -> {
        });
        binding.walkButton.setOnClickListener(view -> {
            if (motion()) {
                view.animate().scaleX(0.9f).scaleY(0.9f).setDuration(90).withEndAction(() ->
                        view.animate().scaleX(1f).scaleY(1f).setInterpolator(new OvershootInterpolator()).setDuration(220).start()).start();
            }
            binding.bottomNav.setSelectedItemId(R.id.tab_walk);
        });
        boolean signedIn = Ui.app(this).auth().signedIn();
        Fragment current = tab(binding.bottomNav.getSelectedItemId());
        if (fits(current, binding.bottomNav.getSelectedItemId(), signedIn) && !current.isHidden()) {
            renderedSignedIn = signedIn;
        } else {
            show(binding.bottomNav.getSelectedItemId());
        }
        highlightWalk(binding.bottomNav.getSelectedItemId() == R.id.tab_walk);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Ui.app(this).authState().observe(getViewLifecycleOwner(), this::onAuthState);
    }

    @Override
    public void onResume() {
        super.onResume();
        UUID pending = Ui.app(this).takePendingListing();
        if (pending != null && binding != null) {
            openListing(pending.toString());
        }
        String tap = Ui.app(this).takePendingTap();
        if (tap != null && binding != null && Ui.app(this).auth().signedIn()) {
            if (tap.isEmpty()) {
                Ui.nav(this).navigate(R.id.action_home_to_notifications);
            } else {
                Ui.openChat(this, tap, null, null, null);
            }
        }
        askForNotifications();
    }

    /** Android 13+ needs consent before phone notifications; asked once, after sign-in. */
    private void askForNotifications() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU || !Ui.app(this).auth().signedIn()) {
            return;
        }
        if (androidx.core.content.ContextCompat.checkSelfPermission(requireContext(),
                android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }
        android.content.SharedPreferences prefs = requireContext().getSharedPreferences("miyav_push", android.content.Context.MODE_PRIVATE);
        if (prefs.getBoolean("asked", false)) {
            return;
        }
        prefs.edit().putBoolean("asked", true).apply();
        notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB, selectedTab);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void onAuthState(AuthState state) {
        boolean signedIn = Ui.app(this).auth().signedIn();
        if (renderedSignedIn == null || renderedSignedIn != signedIn) {
            dropOtherAccountTabs(signedIn);
            Fragment current = tab(binding.bottomNav.getSelectedItemId());
            if (fits(current, binding.bottomNav.getSelectedItemId(), signedIn) && !current.isHidden()) {
                renderedSignedIn = signedIn;
            } else {
                show(binding.bottomNav.getSelectedItemId());
            }
        }
        if (signedIn) {
            resumePending();
        }
    }

    /** Returns the user to the action they tried as a guest. Listing actions are finished by the detail screen. */
    private void resumePending() {
        MiyavApplication app = Ui.app(this);
        Optional<PendingAction> stored = app.auth().pending();
        if (stored.isEmpty() || Ui.nav(this).getCurrentDestination() == null
                || Ui.nav(this).getCurrentDestination().getId() != R.id.homeFragment) {
            return;
        }
        PendingAction action = stored.get();
        if (action.action() == ProtectedAction.APPLY_ADOPTION || action.action() == ProtectedAction.CONTACT_OWNER) {
            if (!action.argument("petId").isEmpty()) {
                openListing(action.argument("petId"));
                return;
            }
        }
        if (action.action() == ProtectedAction.OFFER_WALK && !action.argument("listingId").isEmpty()) {
            Bundle args = new Bundle();
            args.putString("listingId", action.argument("listingId"));
            Ui.nav(this).navigate(R.id.action_global_walk_detail, args);
            return;
        }
        app.auth().takePending();
        switch (action.action()) {
            case CREATE_LISTING -> Ui.nav(this).navigate(R.id.action_home_to_editor);
            case MANAGE_LISTINGS -> {
                Bundle jobs = new Bundle();
                jobs.putString("tab", MyWalksFragment.TAB_REQUESTS);
                Ui.nav(this).navigate(R.id.action_global_my_walks, jobs);
            }
            case PAY -> Ui.nav(this).navigate(R.id.action_global_cover);
            case APPLICATIONS -> Ui.nav(this).navigate(R.id.action_global_applications);
            case WALK -> binding.bottomNav.setSelectedItemId(R.id.tab_walk);
            case EDIT_PROFILE -> binding.bottomNav.setSelectedItemId(R.id.tab_profile);
            case CHANGE_PASSWORD -> Ui.nav(this).navigate(R.id.action_home_to_password);
            case NOTIFICATIONS -> Ui.nav(this).navigate(R.id.action_home_to_notifications);
            case SYNC_FAVORITES -> Ui.nav(this).navigate(R.id.action_global_favorites);
            default -> {
            }
        }
    }

    private void openListing(String petId) {
        Bundle args = new Bundle();
        args.putString("petId", petId);
        Ui.nav(this).navigate(R.id.action_home_to_detail, args);
    }

    /** Opens a main tab from a child screen, such as the NearMe card on the home board. */
    void openTab(int itemId) {
        if (binding != null) {
            binding.bottomNav.setSelectedItemId(itemId);
        }
    }

    /** Opens Xidmətlər on one category. The directory reads this once it is resumed. */
    void openService(Place.Kind kind) {
        pendingService = kind;
        openTab(R.id.tab_vets);
        Fragment current = tab(R.id.tab_vets);
        if (current instanceof ServicesFragment services && services.open(kind)) {
            pendingService = null;
        }
    }

    Place.Kind takePendingService() {
        Place.Kind kind = pendingService;
        pendingService = null;
        return kind;
    }

    private boolean motion() {
        return android.animation.ValueAnimator.areAnimatorsEnabled();
    }

    private void highlightWalk(boolean selected) {
        float scale = selected ? 1.08f : 1f;
        if (motion()) {
            binding.walkButton.animate().scaleX(scale).scaleY(scale).setDuration(200).start();
        } else {
            binding.walkButton.setScaleX(scale);
            binding.walkButton.setScaleY(scale);
        }
        binding.walkButton.setElevation(getResources().getDimension(R.dimen.elevation_fab) * (selected ? 1.4f : 1f));
    }

    private static boolean fits(Fragment current, int itemId, boolean signedIn) {
        if (current == null) {
            return false;
        }
        if (itemId == R.id.tab_listings) {
            return current instanceof HomeBoardFragment;
        }
        if (itemId == R.id.tab_vets) {
            return current instanceof ServicesFragment;
        }
        return signedIn != (current instanceof GuestTab);
    }

    /**
     * Tabs are created once and then shown or hidden, so switching back is instant and keeps the scroll
     * position and filters. A hidden tab is capped at STARTED: it pauses (maps, polling) until shown again.
     */
    private void show(int itemId) {
        boolean signedIn = Ui.app(this).auth().signedIn();
        renderedSignedIn = signedIn;
        FragmentManager tabs = getChildFragmentManager();
        Fragment target = tab(itemId);
        FragmentTransaction transaction = tabs.beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.fade_in_fast, 0);
        if (target != null && !fits(target, itemId, signedIn)) {
            transaction.remove(target);
            target = null;
        }
        for (Fragment other : tabs.getFragments()) {
            if (other != target && isTab(other) && !other.isHidden()) {
                transaction.hide(other);
                transaction.setMaxLifecycle(other, Lifecycle.State.STARTED);
            } else if (!isTab(other) && other.getId() == R.id.tabHost) {
                transaction.remove(other);
            }
        }
        if (target == null) {
            target = create(itemId, signedIn);
            transaction.add(R.id.tabHost, target, TAB_TAG + itemId);
        } else {
            transaction.show(target);
        }
        transaction.setMaxLifecycle(target, Lifecycle.State.RESUMED);
        transaction.commit();
    }

    private static Fragment create(int itemId, boolean signedIn) {
        if (itemId == R.id.tab_vets) {
            return new ServicesFragment();
        } else if (itemId == R.id.tab_walk) {
            return signedIn ? new WalkFragment() : GuestGateFragment.of(ProtectedAction.WALK);
        } else if (itemId == R.id.tab_my_jobs) {
            return signedIn ? new ActivitiesFragment() : GuestGateFragment.of(ProtectedAction.MANAGE_LISTINGS);
        } else if (itemId == R.id.tab_profile) {
            return signedIn ? new ProfileFragment() : new GuestProfileFragment();
        }
        return new HomeBoardFragment();
    }

    private Fragment tab(int itemId) {
        return getChildFragmentManager().findFragmentByTag(TAB_TAG + itemId);
    }

    private static boolean isTab(Fragment fragment) {
        return fragment.getTag() != null && fragment.getTag().startsWith(TAB_TAG);
    }

    /** After sign-in or sign-out the account tabs of the other mode are rebuilt the next time they are opened. */
    private void dropOtherAccountTabs(boolean signedIn) {
        FragmentManager tabs = getChildFragmentManager();
        if (tabs.isStateSaved()) {
            return;
        }
        FragmentTransaction transaction = tabs.beginTransaction();
        boolean changed = false;
        for (Fragment fragment : tabs.getFragments()) {
            if (isTab(fragment) && fragment.isHidden()
                    && !(fragment instanceof HomeBoardFragment)
                    && !(fragment instanceof ServicesFragment)
                    && signedIn == (fragment instanceof GuestTab)) {
                transaction.remove(fragment);
                changed = true;
            }
        }
        if (changed) {
            transaction.commitNow();
        }
    }

    /** Marker for tabs that render the guest variant, so a sign-in swaps them for the real screen. */
    interface GuestTab {
    }
}
