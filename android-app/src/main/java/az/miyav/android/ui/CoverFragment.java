package az.miyav.android.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

import az.miyav.android.MiyavApplication;
import az.miyav.android.R;
import az.miyav.android.databinding.FragmentCoverBinding;
import az.miyav.domain.premium.PremiumPlan;
import az.miyav.domain.premium.PremiumRequest;
import az.miyav.domain.walk.WalkCover;
import az.miyav.domain.walk.WalkListing;
import az.miyav.domain.walk.WalkListingStatus;

import java.util.List;

/** Owner payment tab: the agreed walk total, paid to MIYAV. */
public class CoverFragment extends Fragment {
    private FragmentCoverBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCoverBinding.inflate(inflater, container, false);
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

    private void load() {
        if (binding == null) {
            return;
        }
        binding.rows.removeAllViews();
        Ui.run(this, () -> {
            MiyavApplication app = Ui.app(this);
            var session = app.auth().requireSession();
            return app.walkListings().mine(session).stream()
                    .filter(listing -> listing.ownedBy(session.userId()) && listing.status() == WalkListingStatus.ASSIGNED)
                    .toList();
        }, this::show, code -> {
            if (binding != null) {
                note(Codes.text(code));
            }
        });
    }

    private void show(List<WalkListing> listings) {
        if (binding == null) {
            return;
        }
        binding.rows.removeAllViews();
        if (listings.isEmpty()) {
            note(R.string.cover_empty);
            return;
        }
        for (WalkListing listing : listings) {
            binding.rows.addView(row(listing));
        }
    }

    private View row(WalkListing listing) {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, 0, 0, 28);
        TextView title = new TextView(requireContext());
        String due = Labels.money(WalkCover.due(listing.effectiveTotal()));
        title.setText(listing.details().petName() + " · " + due + " ₼");
        title.setTextColor(requireContext().getColor(R.color.text_primary));
        box.addView(title);
        box.addView(pay(listing, PremiumRequest.Method.M10, due));
        box.addView(pay(listing, PremiumRequest.Method.CARD, due));
        return box;
    }

    private MaterialButton pay(WalkListing listing, PremiumRequest.Method method, String due) {
        boolean card = method == PremiumRequest.Method.CARD;
        MaterialButton button = new MaterialButton(requireContext());
        button.setText(getString(R.string.cover_pay, due,
                getString(card ? R.string.premium_method_card : R.string.premium_method_m10)));
        button.setOnClickListener(view -> {
            String number = card ? PremiumPlan.CARD_NUMBER : PremiumPlan.M10_NUMBER;
            ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("miyav", number));
            }
            Ui.snack(binding.getRoot(), R.string.cover_copied);
            Ui.run(this, () -> {
                MiyavApplication app = Ui.app(this);
                app.walkListings().requestCover(app.auth().requireSession(), listing, card ? "card" : "m10");
                return true;
            }, ok -> {
                if (binding != null) {
                    Ui.snack(binding.getRoot(), R.string.cover_sent);
                }
            }, code -> {
                if (binding != null) {
                    binding.bodyView.setText(Codes.text(code));
                }
            });
        });
        return button;
    }

    private void note(int text) {
        TextView view = new TextView(requireContext());
        view.setText(text);
        view.setTextColor(requireContext().getColor(R.color.text_secondary));
        binding.rows.addView(view);
    }
}
