package az.miyav.android.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;

import az.miyav.android.R;
import az.miyav.android.databinding.FragmentMatingBinding;
import az.miyav.domain.marketplace.CommissionSchedule;
import az.miyav.domain.marketplace.MatingListing;
import az.miyav.domain.marketplace.MoneyQuote;
import az.miyav.domain.pet.PetGender;
import az.miyav.domain.pet.PetSpecies;

import java.math.BigDecimal;
import java.util.List;

/** Publish a mating listing and preview a service price using the live commission rules. */
public class MatingFragment extends Fragment {
    private FragmentMatingBinding binding;
    private Uri photo;
    private final ActivityResultLauncher<String> picker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> photo = uri);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMatingBinding.inflate(inflater, container, false);
        binding.photoButton.setOnClickListener(view -> picker.launch("image/*"));
        binding.publishButton.setOnClickListener(view -> publish());
        binding.priceInput.setOnFocusChangeListener((view, focused) -> {
            if (!focused) {
                quote();
            }
        });
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void quote() {
        String raw = text(binding.priceInput.getText());
        if (raw.isEmpty()) {
            return;
        }
        Ui.run(this, () -> {
            CommissionSchedule schedule = Ui.app(this).marketplace().schedule();
            return schedule.quote(new BigDecimal(raw), "walking", null);
        }, this::showQuote, code -> Ui.snack(binding.getRoot(), code));
    }

    private void showQuote(MoneyQuote quote) {
        if (binding == null) {
            return;
        }
        binding.quoteView.setText(getString(R.string.mating_quote) + ": " + quote.price()
                + " → " + quote.platformAmount() + " / " + quote.providerAmount() + " " + quote.currency()
                + " (" + quote.source().name().toLowerCase() + ", test rates)");
    }

    private void publish() {
        if (photo == null) {
            Snackbar.make(binding.getRoot(), R.string.mating_photo, Snackbar.LENGTH_SHORT).show();
            return;
        }
        Ui.run(this, () -> {
            var app = Ui.app(this);
            var session = app.auth().requireSession();
            byte[] jpeg = JpegEncoder.fromUri(requireContext(), photo, 1600);
            String path = app.petService().media().uploadMatingJpeg(session, jpeg);
            MatingListing listing = new MatingListing(text(binding.nameInput.getText()), text(binding.breedInput.getText()),
                    PetSpecies.DOG, Integer.parseInt(text(binding.ageInput.getText())), PetGender.MALE,
                    new BigDecimal(text(binding.weightInput.getText())), "Bakı",
                    text(binding.healthInput.getText()), "", "", text(binding.descriptionInput.getText()),
                    true, List.of(path));
            return app.marketplace().publishMating(session, listing, 40.409, 49.868);
        }, id -> {
            Snackbar.make(binding.getRoot(), R.string.mating_publish, Snackbar.LENGTH_LONG).show();
            Ui.nav(this).popBackStack();
        }, code -> Ui.snack(binding.getRoot(), code));
    }

    private static String text(CharSequence value) {
        return value == null ? "" : value.toString().trim();
    }
}
