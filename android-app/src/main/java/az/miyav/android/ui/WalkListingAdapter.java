package az.miyav.android.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import az.miyav.android.MiyavApplication;
import az.miyav.android.R;
import az.miyav.android.databinding.ItemWalkListingBinding;
import az.miyav.domain.walk.MyWalks;
import az.miyav.domain.walk.WalkListing;
import az.miyav.domain.walk.WalkListingDetails;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Walk requests on Discover: who, when, where and the price per hour with the total. */
final class WalkListingAdapter extends RecyclerView.Adapter<WalkListingAdapter.Holder> {
    private final List<WalkListing> listings = new ArrayList<>();
    private final MiyavApplication app;
    private final Consumer<WalkListing> onClick;
    private Consumer<WalkListing> onDelete;
    private Consumer<WalkListing> onRestore;
    private Consumer<WalkListing> onCancel;
    private boolean showStatus;
    private MyWalks walks;

    WalkListingAdapter(MiyavApplication app, Consumer<WalkListing> onClick) {
        this.app = app;
        this.onClick = onClick;
    }

    void onDelete(Consumer<WalkListing> onDelete) {
        this.onDelete = onDelete;
    }

    void onRestore(Consumer<WalkListing> onRestore) {
        this.onRestore = onRestore;
    }

    void onCancel(Consumer<WalkListing> onCancel) {
        this.onCancel = onCancel;
    }

    void showStatus(boolean showStatus) {
        this.showStatus = showStatus;
    }

    /** Badges from the member's side ("2 new offers", "Waiting for answer", "Agreed") instead of the raw status. */
    void stages(MyWalks walks) {
        this.walks = walks;
    }

    void replace(List<WalkListing> items) {
        listings.clear();
        listings.addAll(items);
        notifyDataSetChanged();
    }

    void append(List<WalkListing> items) {
        int start = listings.size();
        listings.addAll(items);
        notifyItemRangeInserted(start, items.size());
    }

    boolean isEmpty() {
        return listings.isEmpty();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemWalkListingBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        WalkListing listing = listings.get(position);
        WalkListingDetails details = listing.details();
        Context context = holder.itemView.getContext();
        holder.binding.speciesBadge.setText(Labels.speciesEmoji(details.species()));
        holder.binding.header.setBackgroundColor(Labels.speciesColor(context, details.species()));
        String photo = listing.petPhotoPath().orElse(null);
        if (photo == null) {
            app.photos().forget(holder.binding.photoView);
            holder.binding.speciesBadge.setVisibility(View.VISIBLE);
        } else {
            holder.binding.speciesBadge.setVisibility(View.GONE);
            app.photos().walkPet(holder.binding.photoView, photo);
        }
        holder.binding.titleView.setText(details.petName());
        holder.binding.timeView.setText(Labels.date(details.startsAt()) + " · " + Labels.duration(context, details.durationMinutes()));
        holder.binding.placeView.setText(Labels.walkPlace(details));
        holder.binding.priceView.setText(context.getString(R.string.wl_per_hour, Labels.money(listing.effectivePricePerHour())));
        holder.binding.totalView.setText(context.getString(R.string.wl_total, Labels.money(listing.effectiveTotal()),
                Labels.duration(context, details.durationMinutes())));
        if (walks != null) {
            MyWalks.Stage stage = walks.stage(listing, java.time.Instant.now());
            holder.binding.statusView.setVisibility(View.VISIBLE);
            holder.binding.statusView.setText(WalkStages.badge(context, stage, walks.pendingOffers(listing.id())));
            holder.binding.statusView.setBackgroundTintList(android.content.res.ColorStateList.valueOf(WalkStages.fill(context, stage)));
            holder.binding.statusView.setTextColor(WalkStages.ink(context, stage));
        } else {
            holder.binding.statusView.setVisibility(showStatus ? View.VISIBLE : View.GONE);
            holder.binding.statusView.setText(Labels.status(context, listing.status()));
            holder.binding.statusView.setBackgroundTintList(null);
            holder.binding.statusView.setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.text_primary));
        }
        boolean neverAccepted = listing.walkerId().isEmpty();
        boolean canDelete = onDelete != null && listing.status() == az.miyav.domain.walk.WalkListingStatus.CANCELLED && neverAccepted;
        holder.binding.deleteButton.setVisibility(canDelete ? View.VISIBLE : View.GONE);
        holder.binding.deleteButton.setOnClickListener(canDelete ? view -> onDelete.accept(listing) : null);
        boolean canRestore = onRestore != null && listing.status() == az.miyav.domain.walk.WalkListingStatus.CANCELLED && neverAccepted;
        holder.binding.restoreButton.setVisibility(canRestore ? View.VISIBLE : View.GONE);
        holder.binding.restoreButton.setOnClickListener(canRestore ? view -> onRestore.accept(listing) : null);
        boolean assigned = listing.status() == az.miyav.domain.walk.WalkListingStatus.ASSIGNED;
        boolean open = listing.status() == az.miyav.domain.walk.WalkListingStatus.OPEN && neverAccepted;
        boolean canCancel = onCancel != null && (assigned || open);
        holder.binding.cancelButton.setVisibility(canCancel ? View.VISIBLE : View.GONE);
        holder.binding.cancelButton.setText(assigned ? R.string.walk_cancel : R.string.activities_archive);
        holder.binding.cancelButton.setOnClickListener(canCancel ? view -> onCancel.accept(listing) : null);
        if (listing.status() == az.miyav.domain.walk.WalkListingStatus.CANCELLED && !listing.cancelReason().isBlank()) {
            holder.binding.statusView.setVisibility(View.VISIBLE);
            holder.binding.statusView.setText(holder.binding.statusView.getText() + "\n" + listing.cancelReason());
        }
        holder.itemView.setOnClickListener(view -> onClick.accept(listing));
    }

    @Override
    public int getItemCount() {
        return listings.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ItemWalkListingBinding binding;

        Holder(ItemWalkListingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            binding.getRoot().setClipToOutline(true);
        }
    }
}
