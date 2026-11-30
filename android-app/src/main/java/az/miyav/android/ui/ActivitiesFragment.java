package az.miyav.android.ui;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;

import az.miyav.android.MiyavApplication;
import az.miyav.android.R;
import az.miyav.android.databinding.FragmentActivitiesBinding;
import android.content.res.ColorStateList;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import az.miyav.domain.adoption.AdoptionApplication;
import az.miyav.domain.auth.AuthSession;
import az.miyav.domain.pet.Pet;
import az.miyav.domain.pet.PetStatus;
import az.miyav.domain.user.User;
import az.miyav.domain.walk.MyWalks;
import az.miyav.domain.walk.WalkListing;
import az.miyav.domain.walk.WalkListingStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * İşlərim: each listing appears in one section. Archive cards can be deleted on the server.
 */
public class ActivitiesFragment extends Fragment implements ApplicationAdapter.Actions {
    private static final String TAG = "Activities";
    private FragmentActivitiesBinding binding;
    private PetCardAdapter activePets;
    private PetCardAdapter archivedPets;
    private WalkListingAdapter activeWalks;
    private WalkListingAdapter archivedWalks;
    private ApplicationAdapter applications;
    private boolean showIncoming = true;
    private Loaded loaded;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentActivitiesBinding.inflate(inflater, container, false);
        activePets = new PetCardAdapter(Ui.app(this), true, this::openPet);
        archivedPets = new PetCardAdapter(Ui.app(this), true, this::openPet);
        archivedPets.onDelete(this::confirmPet);
        archivedPets.onRestore(this::restorePet);
        activeWalks = new WalkListingAdapter(Ui.app(this), this::openWalk);
        activeWalks.showStatus(true);
        archivedWalks = new WalkListingAdapter(Ui.app(this), this::openWalk);
        archivedWalks.showStatus(true);
        archivedWalks.onDelete(this::confirmWalk);
        archivedWalks.onRestore(this::restoreWalk);
        activeWalks.onCancel(this::cancelWalk);
        applications = new ApplicationAdapter(this);
        binding.listingList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.walkList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.archiveList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.archiveWalkList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.listingList.setAdapter(activePets);
        binding.walkList.setAdapter(activeWalks);
        binding.archiveList.setAdapter(archivedPets);
        binding.archiveWalkList.setAdapter(archivedWalks);
        binding.applicationList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.applicationList.setAdapter(applications);
        binding.refresh.setColorSchemeResources(R.color.text_on_brand);
        binding.refresh.setProgressBackgroundColorSchemeResource(R.color.brand_coral);
        binding.refresh.setOnRefreshListener(this::load);
        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.activities_listings));
        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.activities_walk_listings));
        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.activities_applications));
        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.activities_archive));
        binding.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showTab(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                load();
            }
        });
        binding.incomingButton.setOnClickListener(view -> {
            showIncoming = true;
            render();
        });
        binding.applicationsButton.setOnClickListener(view -> {
            showIncoming = false;
            render();
        });
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void openPet(Pet pet) {
        if (pet == null || pet.id() == null) {
            return;
        }
        Ui.app(this).cache().remember(pet);
        Bundle args = new Bundle();
        args.putString("petId", pet.id().toString());
        Ui.nav(this).navigate(R.id.action_global_detail, args);
    }

    private void openWalk(WalkListing listing) {
        if (listing == null || listing.id() == null) {
            return;
        }
        Bundle args = new Bundle();
        args.putString("listingId", listing.id().toString());
        Ui.nav(this).navigate(R.id.action_global_walk_detail, args);
    }

    private void load() {
        if (loaded == null && binding != null && !binding.refresh.isRefreshing()) {
            States.loading(binding.state);
        }
        Ui.run(this, () -> {
            MiyavApplication app = Ui.app(this);
            AuthSession session = app.auth().requireSession();
            var pets = Ui.async(() -> app.petService().mine(session));
            var walks = Ui.async(() -> app.walkListings().myWalks(session));
            var sent = Ui.async(() -> app.adoptionService().mine(session));
            List<Pet> petRows = Ui.join(pets);
            List<AdoptionApplication> incomingRows = new ArrayList<>();
            Map<UUID, String> titles = new HashMap<>();
            for (Pet pet : petRows) {
                titles.put(pet.id(), pet.name());
                incomingRows.addAll(app.adoptionService().forPet(session, pet));
            }
            List<AdoptionApplication> sentRows = Ui.join(sent);
            return new Loaded(petRows, Ui.join(walks), sentRows, incomingRows, titles);
        }, result -> {
            if (binding == null) {
                return;
            }
            binding.refresh.setRefreshing(false);
            loaded = result;
            States.hide(binding.state);
            render();
        }, code -> {
            Log.w(TAG, code);
            if (binding == null) {
                return;
            }
            binding.refresh.setRefreshing(false);
            if (loaded == null) {
                States.message(binding.state, R.string.error_generic, this::load);
            } else {
                Ui.snack(binding.getRoot(), R.string.error_generic);
            }
        });
    }

    private void render() {
        if (loaded == null || binding == null) {
            return;
        }
        List<Pet> openPets = new ArrayList<>();
        List<Pet> oldPets = new ArrayList<>();
        for (Pet pet : loaded.pets) {
            if (pet.status() == PetStatus.ARCHIVED || pet.status() == PetStatus.ADOPTED) {
                oldPets.add(pet);
            } else {
                openPets.add(pet);
            }
        }
        var viewer = Ui.app(this).auth().viewer();
        java.util.UUID me = viewer == null ? null : viewer.userId();
        List<WalkListing> openWalks = new ArrayList<>();
        List<WalkListing> oldWalks = new ArrayList<>();
        for (WalkListing listing : loaded.walks) {
            if (me == null || (!listing.ownedBy(me) && !listing.walkedBy(me))) {
                continue;
            }
            if (listing.status() == WalkListingStatus.CANCELLED || listing.status() == WalkListingStatus.COMPLETED) {
                oldWalks.add(listing);
            } else {
                openWalks.add(listing);
            }
        }
        activePets.replace(openPets);
        archivedPets.replace(oldPets);
        activeWalks.stages(loaded.myWalks);
        activeWalks.replace(openWalks);
        archivedWalks.replace(oldWalks);
        binding.listingsEmpty.setVisibility(openPets.isEmpty() ? View.VISIBLE : View.GONE);
        binding.walksEmpty.setVisibility(openWalks.isEmpty() ? View.VISIBLE : View.GONE);
        binding.archiveEmpty.setVisibility(oldPets.isEmpty() && oldWalks.isEmpty() ? View.VISIBLE : View.GONE);
        binding.statListings.setText(openPets.size() + "\n" + getString(R.string.activities_listings));
        binding.statWalks.setText(openWalks.size() + "\n" + getString(R.string.activities_walk_listings));
        int apps = loaded.incoming.size() + loaded.sent.size();
        binding.statApplications.setText(apps + "\n" + getString(R.string.activities_applications));
        List<AdoptionApplication> rows = showIncoming ? loaded.incoming : loaded.sent;
        applications.replace(rows, loaded.titles, showIncoming);
        binding.applicationsEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        binding.incomingButton.setText(getString(R.string.adoption_tab_incoming) + " · " + loaded.incoming.size());
        binding.applicationsButton.setText(getString(R.string.adoption_tab_mine) + " · " + loaded.sent.size());
        int on = ContextCompat.getColor(requireContext(), R.color.brand_coral);
        int off = ContextCompat.getColor(requireContext(), R.color.brand_peach);
        int white = ContextCompat.getColor(requireContext(), R.color.text_on_brand);
        int ink = ContextCompat.getColor(requireContext(), R.color.text_primary);
        binding.incomingButton.setBackgroundTintList(ColorStateList.valueOf(showIncoming ? on : off));
        binding.applicationsButton.setBackgroundTintList(ColorStateList.valueOf(showIncoming ? off : on));
        binding.incomingButton.setTextColor(showIncoming ? white : ink);
        binding.applicationsButton.setTextColor(showIncoming ? ink : white);
    }

    private void showTab(int index) {
        if (binding == null) {
            return;
        }
        binding.listingsPanel.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        binding.walksPanel.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        binding.applicationsPanel.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
        binding.archivePanel.setVisibility(index == 3 ? View.VISIBLE : View.GONE);
    }

    private void cancelWalk(WalkListing listing) {
        if (listing.status() == WalkListingStatus.OPEN) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.activities_archive)
                    .setMessage(R.string.activities_archive)
                    .setPositiveButton(R.string.activities_archive, (dialog, which) -> sendCancel(listing, ""))
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
            return;
        }
        EditText input = new EditText(requireContext());
        input.setHint(R.string.walk_cancel_reason);
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.walk_cancel)
                .setView(input)
                .setPositiveButton(R.string.walk_cancel, (d, which) -> sendCancel(listing, input.getText().toString().trim()))
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        dialog.setOnShowListener(shown -> {
            android.widget.Button ok = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            ok.setEnabled(false);
            input.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    ok.setEnabled(s.toString().trim().length() >= 3);
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });
        });
        dialog.show();
    }

    private void sendCancel(WalkListing listing, String reason) {
        Ui.run(this, () -> {
            MiyavApplication app = Ui.app(this);
            app.walkListings().cancelWithReason(app.auth().requireSession(), listing, reason);
            return Boolean.TRUE;
        }, done -> load(), code -> {
            if (binding != null) {
                Ui.snack(binding.getRoot(), Codes.text(code));
            }
        });
    }

    @Override
    public void accept(AdoptionApplication application) {
        decide(application, true);
    }

    @Override
    public void reject(AdoptionApplication application) {
        decide(application, false);
    }

    @Override
    public void cancel(AdoptionApplication application) {
        Ui.run(this, () -> {
            MiyavApplication app = Ui.app(this);
            AuthSession session = app.auth().requireSession();
            User actor = app.userService().current(session);
            return app.adoptionService().cancel(session, actor, application);
        }, done -> load(), code -> {
            if (binding != null) {
                Ui.snack(binding.getRoot(), Codes.text(code));
            }
        });
    }

    @Override
    public void open(AdoptionApplication application) {
        Bundle args = new Bundle();
        args.putString("petId", application.petId().toString());
        Ui.nav(this).navigate(R.id.action_global_detail, args);
    }

    private void decide(AdoptionApplication application, boolean accept) {
        Ui.run(this, () -> {
            MiyavApplication app = Ui.app(this);
            AuthSession session = app.auth().requireSession();
            User actor = app.userService().current(session);
            Pet pet = app.petService().find(application.petId(), session)
                    .orElseThrow(() -> new az.miyav.common.error.ValidationException("adoption.listing_unavailable"));
            return accept
                    ? app.adoptionService().accept(session, actor, pet, application)
                    : app.adoptionService().reject(session, actor, pet, application);
        }, done -> load(), code -> {
            if (binding != null) {
                Ui.snack(binding.getRoot(), Codes.text(code));
            }
        });
    }

    private void restorePet(Pet pet) {
        Ui.run(this, () -> {
            MiyavApplication app = Ui.app(this);
            app.petService().publish(app.auth().requireSession(), pet);
            return Boolean.TRUE;
        }, done -> load(), code -> {
            if (binding != null) {
                Ui.snack(binding.getRoot(), Codes.text(code));
            }
        });
    }

    private void restoreWalk(WalkListing listing) {
        Ui.run(this, () -> {
            MiyavApplication app = Ui.app(this);
            app.walkListings().reopen(app.auth().requireSession(), listing);
            return Boolean.TRUE;
        }, done -> load(), code -> {
            if (binding != null) {
                Ui.snack(binding.getRoot(), Codes.text(code));
            }
        });
    }

    private void confirmPet(Pet pet) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.listing_delete_forever)
                .setMessage(R.string.listing_delete_confirm)
                .setPositiveButton(R.string.listing_delete_forever, (dialog, which) -> deletePet(pet))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void confirmWalk(WalkListing listing) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.listing_delete_forever)
                .setMessage(R.string.listing_delete_confirm)
                .setPositiveButton(R.string.listing_delete_forever, (dialog, which) -> deleteWalk(listing))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void deletePet(Pet pet) {
        Ui.run(this, () -> {
            MiyavApplication app = Ui.app(this);
            app.petService().deleteArchived(app.auth().requireSession(), pet);
            return Boolean.TRUE;
        }, done -> {
            Ui.snack(binding.getRoot(), R.string.listing_deleted);
            load();
        }, code -> {
            if (binding != null) {
                Ui.snack(binding.getRoot(), Codes.text(code));
            }
        });
    }

    private void deleteWalk(WalkListing listing) {
        Ui.run(this, () -> {
            MiyavApplication app = Ui.app(this);
            app.walkListings().deleteArchived(app.auth().requireSession(), listing);
            return Boolean.TRUE;
        }, done -> {
            Ui.snack(binding.getRoot(), R.string.listing_deleted);
            load();
        }, code -> {
            if (binding != null) {
                Ui.snack(binding.getRoot(), Codes.text(code));
            }
        });
    }

    private static final class Loaded {
        final List<Pet> pets;
        final MyWalks myWalks;
        final List<WalkListing> walks;
        final List<AdoptionApplication> sent;
        final List<AdoptionApplication> incoming;
        final Map<UUID, String> titles;

        Loaded(List<Pet> pets, MyWalks myWalks, List<AdoptionApplication> sent,
               List<AdoptionApplication> incoming, Map<UUID, String> titles) {
            this.pets = pets;
            this.myWalks = myWalks;
            this.walks = myWalks.all();
            this.sent = sent;
            this.incoming = incoming;
            this.titles = titles;
        }
    }
}
