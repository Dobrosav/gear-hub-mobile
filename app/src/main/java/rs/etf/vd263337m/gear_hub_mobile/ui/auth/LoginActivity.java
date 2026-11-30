package rs.etf.vd263337m.gear_hub_mobile.ui.auth;

import android.content.Intent;
import android.graphics.Paint;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import rs.etf.vd263337m.gear_hub_mobile.MainActivity;
import rs.etf.vd263337m.gear_hub_mobile.R;
import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.User;

public class LoginActivity extends AppCompatActivity {

    private TextView tvLoginSubtitle;
    private TextView tvLoginErrorBanner;
    private EditText etUsername;
    private EditText etPassword;
    private AppCompatButton btnLogin;
    private TextView tvGoToRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (DataRepository.getInstance(this).getCurrentUser() != null) {
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        View root = findViewById(R.id.loginRoot);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tvLoginSubtitle = findViewById(R.id.tvLoginSubtitle);
        tvLoginErrorBanner = findViewById(R.id.tvLoginErrorBanner);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvGoToRegister = findViewById(R.id.tvGoToRegister);

        tvGoToRegister.setPaintFlags(tvGoToRegister.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);

        TextWatcher clearErrorWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearLoginError();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        };
        etUsername.addTextChangedListener(clearErrorWatcher);
        etPassword.addTextChangedListener(clearErrorWatcher);

        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        btnLogin.setOnClickListener(v -> attemptLogin());

        tvGoToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    private void attemptLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (username.isEmpty() || password.isEmpty()) {
            showLoginError("Greška pri prijavi: Morate uneti korisničko ime i lozinku.");
            return;
        }

        User loggedIn = DataRepository.getInstance(this).login(username, password);
        if (loggedIn == null) {
            showLoginError(getString(R.string.login_error_message));
            return;
        }

        clearLoginError();
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    /**
     * Prikazuje stanje greške na ekranu prijave (crveni baner i crvene ivice polja bez brisanja unosa).
     */
    private void showLoginError(String message) {
        tvLoginSubtitle.setText(R.string.login_error_subtitle);
        tvLoginErrorBanner.setText(message);
        tvLoginErrorBanner.setVisibility(View.VISIBLE);

        etUsername.setBackgroundResource(R.drawable.bg_input_error);
        etPassword.setBackgroundResource(R.drawable.bg_input_error);
        int redDark = ContextCompat.getColor(this, R.color.text_red_dark);
        etUsername.setTextColor(redDark);
        etPassword.setTextColor(redDark);
    }

    /**
     * Vraća formu prijave u standardno stanje bez greške.
     */
    private void clearLoginError() {
        if (tvLoginErrorBanner.getVisibility() == View.GONE) {
            return;
        }
        tvLoginSubtitle.setText(R.string.login_subtitle);
        tvLoginErrorBanner.setVisibility(View.GONE);

        etUsername.setBackgroundResource(R.drawable.bg_input_normal);
        etPassword.setBackgroundResource(R.drawable.bg_input_normal);
        int normalColor = ContextCompat.getColor(this, R.color.text_primary);
        etUsername.setTextColor(normalColor);
        etPassword.setTextColor(normalColor);
    }
}
