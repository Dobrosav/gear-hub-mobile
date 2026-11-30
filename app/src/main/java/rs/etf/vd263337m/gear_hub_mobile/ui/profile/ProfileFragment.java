package rs.etf.vd263337m.gear_hub_mobile.ui.profile;

import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.fragment.app.Fragment;
import rs.etf.vd263337m.gear_hub_mobile.MainActivity;
import rs.etf.vd263337m.gear_hub_mobile.R;
import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.User;
import rs.etf.vd263337m.gear_hub_mobile.util.FormatUtils;

public class ProfileFragment extends Fragment {

    private LinearLayout layoutProfileEdit;
    private LinearLayout layoutProfileSaved;
    private TextView tvProfileErrorBanner;

    private EditText etFullName;
    private EditText etPhone;
    private EditText etEmail;
    private EditText etCurrentPassword;
    private EditText etNewPassword;

    private TextView tvSavedFullName;
    private TextView tvSavedPhone;
    private TextView tvSavedEmail;
    private TextView tvSavedPasswordStatus;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        DataRepository repo = DataRepository.getInstance(requireContext());
        User user = FormatUtils.getPreviewUser(repo);

        TextView tvTopLogout = view.findViewById(R.id.tvTopLogout);
        layoutProfileEdit = view.findViewById(R.id.layoutProfileEdit);
        layoutProfileSaved = view.findViewById(R.id.layoutProfileSaved);
        tvProfileErrorBanner = view.findViewById(R.id.tvProfileErrorBanner);

        TextView tvUsernameSubtitle = view.findViewById(R.id.tvProfileUsernameSubtitle);
        etFullName = view.findViewById(R.id.etProfileFullName);
        etPhone = view.findViewById(R.id.etProfilePhone);
        etEmail = view.findViewById(R.id.etProfileEmail);
        etCurrentPassword = view.findViewById(R.id.etCurrentPassword);
        etNewPassword = view.findViewById(R.id.etNewPassword);

        tvSavedFullName = view.findViewById(R.id.tvSavedFullName);
        tvSavedPhone = view.findViewById(R.id.tvSavedPhone);
        tvSavedEmail = view.findViewById(R.id.tvSavedEmail);
        tvSavedPasswordStatus = view.findViewById(R.id.tvSavedPasswordStatus);

        AppCompatButton btnSaveProfile = view.findViewById(R.id.btnSaveProfile);
        AppCompatButton btnChangePassword = view.findViewById(R.id.btnChangePassword);
        AppCompatButton btnSavedBackToCatalog = view.findViewById(R.id.btnSavedBackToCatalog);
        AppCompatButton btnSavedLogout = view.findViewById(R.id.btnSavedLogout);

        tvUsernameSubtitle.setText("Korisničko ime: " + user.username);
        etFullName.setText(FormatUtils.fullName(user));
        etPhone.setText(user.phone);
        etEmail.setText(user.email);

        View.OnClickListener logoutClick = v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).logoutToLogin();
            }
        };
        tvTopLogout.setOnClickListener(logoutClick);
        btnSavedLogout.setOnClickListener(logoutClick);

        btnSaveProfile.setOnClickListener(v -> {
            String fullName = etFullName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String email = etEmail.getText().toString().trim();

            if (fullName.isEmpty() || phone.isEmpty() || email.isEmpty()) {
                showError("Greška: Ime i prezime, telefon i email adresa su obavezni.");
                return;
            }
            String[] names = fullName.split("\\s+", 2);
            if (names.length < 2) {
                showError("Greška: Unesite i ime i prezime.");
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                showError("Greška: Unesite ispravnu email adresu.");
                return;
            }

            String firstName = names[0];
            String lastName = names[1];
            boolean saved = repo.updateCurrentUserProfile(firstName, lastName, phone, email, null);
            if (saved) {
                tvProfileErrorBanner.setVisibility(View.GONE);
                showSavedState(fullName, phone, email, false);
            } else {
                showError("Greška: Podaci nisu mogli biti sačuvani.");
            }
        });

        btnChangePassword.setOnClickListener(v -> {
            String currentPw = etCurrentPassword.getText().toString();
            String newPw = etNewPassword.getText().toString();

            if (currentPw.isEmpty() || newPw.isEmpty()) {
                showError("Greška: Unesite i trenutnu i novu lozinku.");
                return;
            }
            User currentUser = repo.getCurrentUser();
            if (currentUser == null) {
                showError("Greška: Nema prijavljenog korisnika.");
                return;
            }
            if (!currentPw.equals(currentUser.password)) {
                showError("Greška: Trenutna lozinka nije tačna.");
                return;
            }
            if (newPw.trim().length() < 6) {
                showError("Greška: Nova lozinka mora imati najmanje 6 karaktera.");
                return;
            }

            if (repo.updateCurrentUserProfile(currentUser.firstName, currentUser.lastName,
                    currentUser.phone, currentUser.email, newPw)) {
                tvProfileErrorBanner.setVisibility(View.GONE);
                etCurrentPassword.setText("");
                etNewPassword.setText("");
                showSavedState(FormatUtils.fullName(currentUser),
                        currentUser.phone,
                        currentUser.email,
                        true);
            } else {
                showError("Greška: Neuspešno ažuriranje profila.");
            }
        });

        btnSavedBackToCatalog.setOnClickListener(v -> {
            layoutProfileSaved.setVisibility(View.GONE);
            layoutProfileEdit.setVisibility(View.VISIBLE);
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(MainActivity.Tab.CATALOG);
            }
        });
    }

    private void showError(String message) {
        tvProfileErrorBanner.setText(message);
        tvProfileErrorBanner.setVisibility(View.VISIBLE);
    }

    private void showSavedState(String fullName, String phone, String email, boolean passwordChanged) {
        tvSavedFullName.setText(fullName);
        tvSavedPhone.setText("Telefon: " + phone);
        tvSavedEmail.setText("Email: " + email);
        tvSavedPasswordStatus.setText(passwordChanged
                ? "Lozinka: Uspešno ažurirana"
                : "Lozinka: Nepromenjena");

        layoutProfileEdit.setVisibility(View.GONE);
        layoutProfileSaved.setVisibility(View.VISIBLE);
    }
}
