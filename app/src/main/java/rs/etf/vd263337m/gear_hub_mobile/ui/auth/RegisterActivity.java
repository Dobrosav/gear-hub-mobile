package rs.etf.vd263337m.gear_hub_mobile.ui.auth;

import android.graphics.Paint;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import rs.etf.vd263337m.gear_hub_mobile.R;
import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.User;

public class RegisterActivity extends AppCompatActivity {

    private ScrollView registerScrollView;
    private TextView tvRegisterErrorBanner;
    private EditText etFirstName;
    private EditText etLastName;
    private EditText etPhone;
    private EditText etEmail;
    private EditText etRegUsername;
    private EditText etRegPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        View root = findViewById(R.id.registerRoot);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        registerScrollView = findViewById(R.id.registerScrollView);
        tvRegisterErrorBanner = findViewById(R.id.tvRegisterErrorBanner);
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etRegUsername = findViewById(R.id.etRegUsername);
        etRegPassword = findViewById(R.id.etRegPassword);

        TextView tvBackToLoginTop = findViewById(R.id.tvBackToLoginTop);
        TextView tvGoToLogin = findViewById(R.id.tvGoToLogin);
        AppCompatButton btnRegister = findViewById(R.id.btnRegister);

        tvGoToLogin.setPaintFlags(tvGoToLogin.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);

        View.OnClickListener closeListener = v -> finish();
        tvBackToLoginTop.setOnClickListener(closeListener);
        tvGoToLogin.setOnClickListener(closeListener);

        btnRegister.setOnClickListener(v -> {
            String firstName = etFirstName.getText().toString().trim();
            String lastName = etLastName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String username = etRegUsername.getText().toString().trim();
            String password = etRegPassword.getText().toString();

            if (firstName.isEmpty() || lastName.isEmpty() || phone.isEmpty()
                    || email.isEmpty() || username.isEmpty() || password.isEmpty()) {
                showRegisterError("Greška: Sva polja su obavezna za kreiranje novog naloga.");
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                showRegisterError("Greška: Unesite ispravnu email adresu.");
                return;
            }
            if (password.trim().length() < 6) {
                showRegisterError("Greška: Lozinka mora imati najmanje 6 karaktera.");
                return;
            }
            User created = DataRepository.getInstance(this).register(
                    firstName, lastName, phone, email, username, password);
            if (created == null) {
                showRegisterError("Korisničko ime je već u upotrebi. Izaberite drugo.");
                return;
            }
            tvRegisterErrorBanner.setVisibility(View.GONE);
            Toast.makeText(this, "Nalog je uspešno kreiran. Možete se prijaviti.", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void showRegisterError(String message) {
        tvRegisterErrorBanner.setText(message);
        tvRegisterErrorBanner.setVisibility(View.VISIBLE);
        registerScrollView.smoothScrollTo(0, 0);
    }
}
