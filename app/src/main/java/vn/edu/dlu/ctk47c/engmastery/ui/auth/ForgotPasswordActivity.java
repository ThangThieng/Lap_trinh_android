package vn.edu.dlu.ctk47c.engmastery.ui.auth;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.data.repository.UserRepository;
import vn.edu.dlu.ctk47c.engmastery.databinding.ActivityForgotPasswordBinding;

public class ForgotPasswordActivity extends AppCompatActivity {

    private ActivityForgotPasswordBinding binding;
    private UserRepository userRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityForgotPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Sử dụng Singleton để đồng bộ và tiết kiệm bộ nhớ
        userRepository = UserRepository.getInstance();

        setupClickListeners();
    }

    private void setupClickListeners() {
        binding.btnSendResetLink.setOnClickListener(v -> resetPassword());
        binding.tvBackToLogin.setOnClickListener(v -> finish());
    }

    private void resetPassword() {
        String email = binding.etForgotEmail.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            binding.etForgotEmail.setError(getString(R.string.error_invalid_email));
            return;
        }

        showLoading(true);

        userRepository.resetPassword(email)
                .addOnCompleteListener(task -> {
                    showLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(ForgotPasswordActivity.this, getString(R.string.reset_password_success), Toast.LENGTH_LONG).show();
                        finish();
                    } else {
                        String errorMsg = task.getException() != null ? task.getException().getMessage() : getString(R.string.error_unknown);
                        Toast.makeText(ForgotPasswordActivity.this, getString(R.string.reset_password_failed, errorMsg), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void showLoading(boolean isLoading) {
        if (binding == null) return;
        binding.btnSendResetLink.setEnabled(!isLoading);
        binding.btnSendResetLink.setText(isLoading ? getString(R.string.loading) : getString(R.string.btn_send_reset_link));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null; // Giải phóng bộ nhớ
    }
}