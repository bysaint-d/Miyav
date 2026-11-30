package az.miyav.android.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import az.miyav.android.BuildConfig;
import az.miyav.android.R;
import az.miyav.android.databinding.FragmentSettingsBinding;

/** Password, blocked people and the privacy policy. Account deletion stays on Profile. */
public class SettingsFragment extends Fragment {
    private FragmentSettingsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        binding.toolbar.setNavigationOnClickListener(view -> Ui.nav(this).popBackStack());
        binding.versionView.setText(getString(R.string.profile_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE));
        binding.passwordButton.setVisibility(Ui.app(this).auth().usesPassword() ? View.VISIBLE : View.GONE);
        binding.passwordButton.setOnClickListener(view -> Ui.nav(this).navigate(R.id.action_settings_to_password));
        binding.blockedButton.setOnClickListener(view -> SafetyActions.manage(this));
        binding.privacyPolicyButton.setOnClickListener(view -> InfoFragment.open(this, InfoFragment.PRIVACY));
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
