package ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns; // ВАЖНО: Импорт для жесткой проверки почты
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.habitflow.R;
import logic.AuthManager;

public class RegisterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        EditText etUser = findViewById(R.id.etRegUser);
        EditText etPass = findViewById(R.id.etRegPass);
        EditText etEmail = findViewById(R.id.etRegEmail);
        Button btnRegister = findViewById(R.id.btnDoRegister);
        Button btnBack = findViewById(R.id.btnBack);

        btnRegister.setEnabled(false);

        etPass.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnRegister.setEnabled(s.length() >= 6);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnRegister.setOnClickListener(v -> {
            String username = etUser.getText().toString().trim();
            String password = etPass.getText().toString().trim();
            String email = etEmail.getText().toString().trim();

            if (username.length() < 3) {
                Toast.makeText(this, "Логин должен быть длиннее 3 символов", Toast.LENGTH_SHORT).show();
                return;
            }

            if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Введен неверный формат Email! Пример: name@mail.ru", Toast.LENGTH_LONG).show();
                return;
            }

            new Thread(() -> {
                AuthManager authManager = AuthManager.getInstance(this);

                boolean isSuccess = authManager.registerUser(username, password, email);

                runOnUiThread(() -> {
                    if (isSuccess) {
                        Toast.makeText(this, "Регистрация успешна!", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Этот логин или Email уже заняты!", Toast.LENGTH_LONG).show();
                    }
                });
            }).start();
        });

        btnBack.setOnClickListener(v -> finish());
    }
}