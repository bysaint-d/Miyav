package az.miyav.android.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.appcompat.app.AlertDialog;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import az.miyav.android.AppLocale;
import az.miyav.android.MiyavApplication;
import az.miyav.android.R;
import az.miyav.android.databinding.FragmentProfileBinding;
import az.miyav.common.error.AppException;
import az.miyav.common.locale.LocaleCode;
import az.miyav.domain.user.User;
import az.miyav.domain.walk.MemberStats;

/** Account center: identity, preferences, privacy, and one sign-out plus account deletion. Pets stay on Home. */
public class ProfileFragment extends Fragment {
    private static final String SUPPORT_WHATSAPP = "994503477306";
    private FragmentProfileBinding binding;
    private boolean bindingLanguage;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        binding.editButton.setOnClickListener(view -> Ui.nav(this).navigate(R.id.action_global_profile_edit));
        binding.walletButton.setOnClickListener(view -> Ui.nav(this).navigate(R.id.action_global_wallet));
        binding.contractButton.setOnClickListener(view -> Ui.nav(this).navigate(R.id.action_global_payout));
        binding.notificationsButton.setOnClickListener(view -> Ui.nav(this).navigate(R.id.action_home_to_notifications));
        binding.privacyButton.setOnClickListener(view -> Ui.nav(this).navigate(R.id.action_global_settings));
        binding.helpButton.setOnClickListener(view -> InfoFragment.open(this, InfoFragment.HELP));
        binding.termsButton.setOnClickListener(view -> InfoFragment.open(this, InfoFragment.TERMS));
        binding.supportButton.setOnClickListener(view ->
                Contact.whatsApp(requireContext(), SUPPORT_WHATSAPP, getString(R.string.profile_support_message)));
        binding.logoutButton.setOnClickListener(view -> new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.auth_logout_confirm)
                .setPositiveButton(R.string.profile_sign_out, (dialog, which) -> logout())
                .setNegativeButton(android.R.string.cancel, null)
                .show());
        binding.deleteAccountButton.setOnClickListener(view -> confirmDelete());
        binding.refresh.setColorSchemeResources(R.color.text_on_brand);
        binding.refresh.setProgressBackgroundColorSchemeResource(R.color.brand_coral);
        binding.refresh.setOnRefreshListener(this::load);
        bindLanguage();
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

    private void bindLanguage() {
        String current = AppLocale.current(requireContext());
        bindingLanguage = true;
        binding.languageGroup.check(switch (current) {
            case "en" -> R.id.languageEn;
            case "ru" -> R.id.languageRu;
            default -> R.id.languageAz;
        });
        bindingLanguage = false;
        binding.languageGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked || bindingLanguage || binding == null) {
                return;
            }
            String tag = checkedId == R.id.languageEn ? "en" : checkedId == R.id.languageRu ? "ru" : "az";
            if (tag.equals(AppLocale.current(requireContext()))) {
                return;
            }
            MiyavApplication app = Ui.app(this);
            app.io().execute(() -> {
                try {
                    app.userService().updateLocale(app.auth().requireSession(), LocaleCode.fromTag(tag));
                } catch (AppException ignored) {
                    // The device language still changes; the profile syncs on the next successful save.
                }
            });
            AppLocale.select(requireActivity(), tag);
        });
    }

    private void load() {
        Ui.run(this, () -> {
            MiyavApplication app = Ui.app(this);
            var session = app.auth().requireSession();
            User user = app.userService().current(session);
            MemberStats stats = profileStats(app, session, user.id());
            return new Loaded(user, stats);
        }, loaded -> {
            if (binding == null) {
                return;
            }
            binding.refresh.setRefreshing(false);
            fill(loaded.user, loaded.stats);
        }, code -> {
            if (binding != null) {
                binding.refresh.setRefreshing(false);
                Ui.snack(binding.getRoot(), R.string.error_generic);
            }
        });
    }

    /** member_stats when the database function exists; otherwise the same two figures from ratings and the wallet. */
    private static MemberStats profileStats(MiyavApplication app, az.miyav.domain.auth.AuthSession session, java.util.UUID userId) {
        try {
            MemberStats stats = app.walkListings().memberStats(session, userId).orElse(null);
            if (stats != null && (stats.showRating() || stats.showCompleted())) {
                return stats;
            }
        } catch (RuntimeException ignored) {
            // The function is not deployed yet, or the call failed. The fallback below uses the same numbers.
        }
        try {
            var rating = app.walkListings().walkerRatings(session, java.util.List.of(userId)).get(userId);
            int completed = app.wallets().wallet(session).completedWalks();
            MemberStats stats = new MemberStats(userId, rating == null ? null : rating.average(),
                    rating == null ? 0 : rating.count(), completed);
            return stats.showRating() || stats.showCompleted() ? stats : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private void fill(User user, MemberStats stats) {
        binding.nameView.setText(user.fullName());
        ProfileStats.bind(requireContext(), binding.statsRow, binding.ratingView, binding.jobsView, stats);
        String contact = user.phone() == null || user.phone().isBlank() ? user.email() : user.phone();
        String place = user.district().isEmpty() ? user.city() : user.city() + ", " + user.district();
        binding.metaView.setText(place.isEmpty() ? contact : getString(R.string.format_pair, contact, place));
        Ui.app(this).photos().avatar(binding.avatarView, user);
    }

    private void confirmDelete() {
        View form = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_delete_account, null);
        android.widget.EditText input = form.findViewById(R.id.deleteConfirmInput);
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.account_delete_prompt)
                .setView(form)
                .setPositiveButton(R.string.account_delete_confirm, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        dialog.setOnShowListener(shown -> {
            Button confirm = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            confirm.setEnabled(false);
            input.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    confirm.setEnabled("DELETE".equals(s == null ? "" : s.toString()));
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });
            confirm.setOnClickListener(view -> {
                if (!"DELETE".equals(input.getText() == null ? "" : input.getText().toString())) {
                    return;
                }
                dialog.dismiss();
                deleteAccount();
            });
        });
        dialog.show();
    }

    private void deleteAccount() {
        MiyavApplication app = Ui.app(this);
        accountBusy(true);
        Ui.run(this, () -> {
            app.auth().deleteAccount();
            return Boolean.TRUE;
        }, done -> {
            Ui.app(this).onSignedOut();
            Ui.nav(this).navigate(R.id.action_global_home);
            Ui.snack(requireActivity().findViewById(android.R.id.content), R.string.account_deleted);
        }, code -> {
            accountBusy(false);
            if (binding != null) {
                Ui.snack(binding.getRoot(), Codes.text(code));
            }
        });
    }

    private void accountBusy(boolean busy) {
        if (binding == null) {
            return;
        }
        binding.accountProgress.setVisibility(busy ? View.VISIBLE : View.GONE);
        binding.deleteAccountButton.setEnabled(!busy);
        binding.logoutButton.setEnabled(!busy);
    }

    private void logout() {
        MiyavApplication app = Ui.app(this);
        Ui.run(this, () -> {
            app.onSignedOut();
            try {
                app.auth().signOut();
            } catch (AppException ignored) {
                // The local session is cleared even when the server cannot be reached.
            }
            return Boolean.TRUE;
        }, done -> {
            Ui.app(this).onSignedOut();
            Ui.nav(this).navigate(R.id.action_global_home);
        }, code -> {
            if (binding != null) {
                Ui.snack(binding.getRoot(), R.string.error_generic);
            }
        });
    }

    private record Loaded(User user, MemberStats stats) {
    }
}
