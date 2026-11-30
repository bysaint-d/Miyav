package az.miyav.android.ui;

import android.os.Bundle;
import android.util.Log;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import az.miyav.android.MiyavApplication;
import az.miyav.android.R;
import az.miyav.android.databinding.FragmentHomeBoardBinding;
import az.miyav.android.databinding.ItemListingMiniBinding;
import az.miyav.domain.auth.ProtectedAction;
import az.miyav.domain.pet.Pet;
import az.miyav.domain.pet.PetProfile;
import az.miyav.domain.pet.PetQuery;
import az.miyav.domain.place.Place;
import az.miyav.domain.walk.WalkListing;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Əsas: the member's pets, four services, and three separate listing rails. */
public class HomeBoardFragment extends Fragment {
    private static final String TAG = "HomeBoard";
    private static final int RAIL = 10;
    private FragmentHomeBoardBinding binding;
    private final PetsAdapter pets = new PetsAdapter();
    private final CardsAdapter walks = new CardsAdapter();
    private final CardsAdapter adoption = new CardsAdapter();
    private final CardsAdapter latest = new CardsAdapter();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBoardBinding.inflate(inflater, container, false);
        rail(binding.petRail, pets);
        rail(binding.walkRail, walks);
        rail(binding.adoptionRail, adoption);
        rail(binding.latestRail, latest);
        shortcut(binding.serviceVet, Place.Kind.VET);
        shortcut(binding.serviceShop, Place.Kind.PET_SHOP);
        shortcut(binding.serviceGrooming, Place.Kind.GROOMING);
        shortcut(binding.serviceTraining, Place.Kind.TRAINING);
        binding.messagesButton.setOnClickListener(view -> {
            if (Gate.require(this, ProtectedAction.SEND_MESSAGE)) {
                Ui.nav(this).navigate(R.id.action_global_inbox);
            }
        });
        binding.notificationsButton.setOnClickListener(view -> {
            if (Gate.require(this, ProtectedAction.NOTIFICATIONS)) {
                Ui.nav(this).navigate(R.id.action_home_to_notifications);
            }
        });
        binding.petsAllButton.setOnClickListener(view -> {
            if (Gate.require(this, ProtectedAction.EDIT_PROFILE)) {
                Ui.nav(this).navigate(R.id.action_global_my_pets);
            }
        });
        binding.addPetButton.setOnClickListener(view -> {
            if (Gate.require(this, ProtectedAction.EDIT_PROFILE)) {
                PetEditorSheet.open(getChildFragmentManager(), null);
            }
        });
        binding.walksAllButton.setOnClickListener(view -> openListings("walks"));
        binding.adoptionAllButton.setOnClickListener(view -> openListings("adoption"));
        binding.searchInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                openListings(Ui.text(binding.searchInput).isEmpty() ? "walks" : "adoption");
                return true;
            }
            return false;
        });
        binding.refresh.setColorSchemeResources(R.color.text_on_brand);
        binding.refresh.setProgressBackgroundColorSchemeResource(R.color.brand_coral);
        binding.refresh.setOnRefreshListener(this::load);
        getChildFragmentManager().setFragmentResultListener(PetEditorSheet.RESULT, getViewLifecycleOwner(), (key, result) -> load());
        load();
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshUnread();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void shortcut(az.miyav.android.databinding.ItemServiceShortcutBinding card, Place.Kind kind) {
        card.iconView.setImageResource(PlaceLabels.icon(kind));
        card.iconView.setBackgroundResource(R.drawable.bg_round_surface);
        card.titleView.setText(PlaceLabels.title(kind));
        card.getRoot().setOnClickListener(view -> {
            if (getParentFragment() instanceof HomeFragment home) {
                home.openService(kind);
            }
        });
    }

    private void openPetActions(PetProfile pet) {
        if (!Gate.require(this, ProtectedAction.EDIT_PROFILE)) {
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(pet.name())
                .setItems(new CharSequence[]{
                        getString(R.string.pet_action_details),
                        getString(R.string.pet_action_walk)
                }, (dialog, which) -> {
                    if (which == 0) {
                        PetEditorSheet.open(getChildFragmentManager(), pet);
                        return;
                    }
                    Bundle args = new Bundle();
                    args.putString("listingId", "");
                    args.putString("petId", pet.id().toString());
                    Ui.nav(this).navigate(R.id.action_global_walk_editor, args);
                })
                .show();
    }

    private void openListings(String mode) {
        Bundle args = new Bundle();
        args.putString("mode", mode);
        args.putString("query", binding == null ? "" : Ui.text(binding.searchInput));
        Ui.nav(this).navigate(R.id.action_global_listings, args);
    }

    private static void rail(RecyclerView list, RecyclerView.Adapter<?> adapter) {
        list.setLayoutManager(new LinearLayoutManager(list.getContext(), LinearLayoutManager.HORIZONTAL, false));
        list.setAdapter(adapter);
        list.setNestedScrollingEnabled(false);
    }

    private void load() {
        if (binding != null && !binding.refresh.isRefreshing()) {
            binding.refresh.setRefreshing(true);
        }
        Ui.run(this, () -> {
            MiyavApplication app = Ui.app(this);
            var viewer = app.auth().viewer();
            List<PetProfile> mine = List.of();
            if (app.auth().signedIn()) {
                try {
                    mine = app.myPets().mine(app.auth().requireSession());
                } catch (RuntimeException exception) {
                    Log.w(TAG, "pets", exception);
                }
            }
            List<WalkListing> walkPage = app.safety().visible(viewer,
                    app.walkListings().board(viewer, null, null, RAIL, 0), WalkListing::ownerId);
            List<Pet> adoptionPage = app.safety().visible(viewer,
                    app.discovery().discover(viewer, new PetQuery(null, "", "", RAIL, 0)), Pet::ownerId);
            List<WalkListing> recentWalks = app.safety().visible(viewer,
                    app.walkListings().recent(viewer, 12), WalkListing::ownerId);
            List<Pet> recentPets = app.safety().visible(viewer,
                    app.discovery().discover(viewer, new PetQuery(null, "", "", 12, 0)), Pet::ownerId);
            return new Board(mine, walkPage, adoptionPage, merge(recentWalks, recentPets));
        }, board -> {
            if (binding == null) {
                return;
            }
            binding.refresh.setRefreshing(false);
            pets.replace(board.pets);
            walks.replaceWalks(board.walks);
            adoption.replacePets(board.adoption);
            latest.replaceLatest(board.latest);
            binding.petRail.setVisibility(board.pets.isEmpty() ? View.GONE : View.VISIBLE);
            binding.petsEmpty.setVisibility(board.pets.isEmpty() ? View.VISIBLE : View.GONE);
            binding.walkRail.setVisibility(board.walks.isEmpty() ? View.GONE : View.VISIBLE);
            binding.walksEmpty.setVisibility(board.walks.isEmpty() ? View.VISIBLE : View.GONE);
            binding.adoptionRail.setVisibility(board.adoption.isEmpty() ? View.GONE : View.VISIBLE);
            binding.adoptionEmpty.setVisibility(board.adoption.isEmpty() ? View.VISIBLE : View.GONE);
            binding.latestRail.setVisibility(board.latest.isEmpty() ? View.GONE : View.VISIBLE);
            binding.latestEmpty.setVisibility(board.latest.isEmpty() ? View.VISIBLE : View.GONE);
        }, code -> {
            Log.w(TAG, code);
            if (binding != null) {
                binding.refresh.setRefreshing(false);
                Ui.snack(binding.getRoot(), R.string.error_generic);
            }
        });
    }

    private void refreshUnread() {
        if (binding == null || !Ui.app(this).auth().signedIn()) {
            if (binding != null) {
                binding.messagesDot.setVisibility(View.GONE);
            }
            return;
        }
        var app = Ui.app(this);
        Ui.run(this, () -> app.messaging().unreadCount(app.auth().requireSession()),
                count -> {
                    if (binding != null) {
                        binding.messagesDot.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
                    }
                },
                code -> {
                    if (binding != null) {
                        binding.messagesDot.setVisibility(View.GONE);
                    }
                });
    }

    /** Newest first. A listing appears once inside this rail. */
    private static List<Latest> merge(List<WalkListing> walks, List<Pet> pets) {
        List<Latest> rows = new ArrayList<>();
        for (WalkListing walk : walks) {
            rows.add(new Latest(walk, walk.createdAt()));
        }
        for (Pet pet : pets) {
            rows.add(new Latest(pet, pet.extras().createdAt().orElse(null)));
        }
        rows.sort(Comparator.comparing((Latest row) -> row.at == null).thenComparing(
                row -> row.at == null ? Instant.EPOCH : row.at, Comparator.reverseOrder()));
        List<Latest> unique = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (Latest row : rows) {
            String key = row.walk != null ? "w:" + row.walk.id() : "p:" + row.pet.id();
            if (seen.contains(key)) {
                continue;
            }
            seen.add(key);
            unique.add(row);
            if (unique.size() == 12) {
                break;
            }
        }
        return unique;
    }

    private void openPet(Pet pet) {
        Bundle args = new Bundle();
        args.putString("petId", pet.id().toString());
        Ui.nav(this).navigate(R.id.action_home_to_detail, args);
    }

    private void openWalk(WalkListing listing) {
        Bundle args = new Bundle();
        args.putString("listingId", listing.id().toString());
        Ui.nav(this).navigate(R.id.action_global_walk_detail, args);
    }

    private static final class Board {
        final List<PetProfile> pets;
        final List<WalkListing> walks;
        final List<Pet> adoption;
        final List<Latest> latest;

        Board(List<PetProfile> pets, List<WalkListing> walks, List<Pet> adoption, List<Latest> latest) {
            this.pets = pets;
            this.walks = walks;
            this.adoption = adoption;
            this.latest = latest;
        }
    }

    private static final class Latest {
        final Pet pet;
        final WalkListing walk;
        final Instant at;

        Latest(WalkListing walk, Instant at) {
            this.walk = walk;
            this.pet = null;
            this.at = at;
        }

        Latest(Pet pet, Instant at) {
            this.pet = pet;
            this.walk = null;
            this.at = at;
        }
    }

    private final class PetsAdapter extends RecyclerView.Adapter<PetsAdapter.Holder> {
        private final List<PetProfile> rows = new ArrayList<>();

        void replace(List<PetProfile> next) {
            rows.clear();
            rows.addAll(next);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(ItemListingMiniBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            PetProfile pet = rows.get(position);
            holder.binding.titleView.setText(pet.name());
            holder.binding.subtitleView.setText(MyAnimalsFragment.meta(holder.itemView.getContext(), pet));
            if (pet.photoPath() == null) {
                holder.binding.photoView.setImageTintList(android.content.res.ColorStateList.valueOf(
                        holder.itemView.getContext().getColor(R.color.brand_coral)));
                holder.binding.photoView.setImageResource(R.drawable.ic_paw);
            } else {
                holder.binding.photoView.setImageTintList(null);
                Ui.app(HomeBoardFragment.this).photos().pet(holder.binding.photoView, pet.photoPath());
            }
            holder.itemView.setOnClickListener(view -> openPetActions(pet));
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        final class Holder extends RecyclerView.ViewHolder {
            final ItemListingMiniBinding binding;

            Holder(ItemListingMiniBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    private final class CardsAdapter extends RecyclerView.Adapter<CardsAdapter.Holder> {
        private final List<Pet> pets = new ArrayList<>();
        private final List<WalkListing> walks = new ArrayList<>();
        private final List<Latest> mixed = new ArrayList<>();

        void replacePets(List<Pet> next) {
            pets.clear();
            pets.addAll(next);
            walks.clear();
            mixed.clear();
            notifyDataSetChanged();
        }

        void replaceWalks(List<WalkListing> next) {
            walks.clear();
            walks.addAll(next);
            pets.clear();
            mixed.clear();
            notifyDataSetChanged();
        }

        void replaceLatest(List<Latest> next) {
            mixed.clear();
            mixed.addAll(next);
            pets.clear();
            walks.clear();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(ItemListingMiniBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            if (!mixed.isEmpty()) {
                Latest row = mixed.get(position);
                if (row.walk != null) {
                    bindWalk(holder, row.walk);
                } else {
                    bindPet(holder, row.pet);
                }
            } else if (!walks.isEmpty()) {
                bindWalk(holder, walks.get(position));
            } else {
                bindPet(holder, pets.get(position));
            }
        }

        private void bindPet(Holder holder, Pet pet) {
            holder.binding.titleView.setText(pet.name());
            holder.binding.subtitleView.setText(holder.itemView.getContext().getString(R.string.format_icon_label,
                    Labels.speciesEmoji(pet.species()), Labels.age(holder.itemView.getContext(), pet.ageMonths())));
            String photo = pet.photoPaths().isEmpty() ? null : pet.photoPaths().get(0);
            photo(holder, photo, false);
            holder.itemView.setOnClickListener(view -> openPet(pet));
        }

        private void bindWalk(Holder holder, WalkListing listing) {
            holder.binding.titleView.setText(listing.details().petName());
            holder.binding.subtitleView.setText(listing.details().city());
            photo(holder, listing.petPhotoPath().orElse(null), true);
            holder.itemView.setOnClickListener(view -> openWalk(listing));
        }

        private void photo(Holder holder, String path, boolean walk) {
            if (path == null) {
                holder.binding.photoView.setImageTintList(android.content.res.ColorStateList.valueOf(
                        holder.itemView.getContext().getColor(R.color.brand_coral)));
                holder.binding.photoView.setImageResource(R.drawable.ic_paw);
            } else {
                holder.binding.photoView.setImageTintList(null);
                if (walk) {
                    Ui.app(HomeBoardFragment.this).photos().walkPet(holder.binding.photoView, path);
                } else {
                    Ui.app(HomeBoardFragment.this).photos().listing(holder.binding.photoView, path, R.drawable.ic_paw);
                }
            }
        }

        @Override
        public int getItemCount() {
            if (!mixed.isEmpty()) {
                return mixed.size();
            }
            return walks.isEmpty() ? pets.size() : walks.size();
        }

        final class Holder extends RecyclerView.ViewHolder {
            final ItemListingMiniBinding binding;

            Holder(ItemListingMiniBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
