package ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.example.habitflow.R;

public class ResetPasswordActivity extends AppCompatActivity {

    private EditText emailInput;
    private Button resetPasswordButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset_password);

        Button btnBack = findViewById(R.id.btnBackFromReset);

        btnBack.setOnClickListener(v -> finish());

        emailInput = findViewById(R.id.emailEditText);
        resetPasswordButton = findViewById(R.id.resetButton);

        resetPasswordButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = emailInput.getText().toString().trim();

                if (email.isEmpty()) {
                    Toast.makeText(ResetPasswordActivity.this, "Введите ваш Email!", Toast.LENGTH_SHORT).show();
                } else {
                    resetPasswordByEmail(email);
                }
            }
        });
    }

    public void resetPasswordByEmail(String email) {
        Toast.makeText(this, "Отправка запроса...", Toast.LENGTH_SHORT).show();

        com.google.firebase.auth.FirebaseAuth auth = com.google.firebase.auth.FirebaseAuth.getInstance();

        auth.sendPasswordResetEmail(email.trim())
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(ResetPasswordActivity.this,
                                "Инструкция отправлена на вашу почту!", Toast.LENGTH_LONG).show();
                        finish();
                    } else {
                        String error = task.getException() != null ? task.getException().getMessage() : "Ошибка сети";
                        Toast.makeText(ResetPasswordActivity.this, "Ошибка: " + error, Toast.LENGTH_LONG).show();
                    }
                });
    }
}