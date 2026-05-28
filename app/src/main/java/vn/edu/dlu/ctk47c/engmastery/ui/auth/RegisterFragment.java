package vn.edu.dlu.ctk47c.engmastery.ui.auth;

import android.os.Bundle;
import android.text.TextUtils;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.data.repository.UserRepository;
import vn.edu.dlu.ctk47c.engmastery.databinding.FragmentRegisterBinding;

public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private UserRepository userRepository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        userRepository = UserRepository.getInstance();
        setupClickListeners();
    }

    private void setupClickListeners() {
        binding.btnSignUp.setOnClickListener(v -> registerWithEmailPassword());
        binding.tvSwitchToLogin.setOnClickListener(v -> {
            if (getActivity() instanceof AuthActivity) {
                ((AuthActivity) getActivity()).showLoginFragment();
            }
        });
        binding.cbShowPassword.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                binding.etPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                binding.etConfirmPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            } else {
                binding.etPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
                binding.etConfirmPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            }
            binding.etPassword.setSelection(binding.etPassword.getText().length());
            binding.etConfirmPassword.setSelection(binding.etConfirmPassword.getText().length());
        });
    }

    private void registerWithEmailPassword() {
        String name = binding.etName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();
        String confirmPassword = binding.etConfirmPassword.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            binding.etName.setError(getString(R.string.error_invalid_name));
            return;
        }
        if (TextUtils.isEmpty(email)) {
            binding.etEmail.setError(getString(R.string.error_invalid_email));
            return;
        }
        if (password.length() < 6) {
            binding.etPassword.setError(getString(R.string.error_invalid_password));
            return;
        }
        if (!password.equals(confirmPassword)) {
            binding.etConfirmPassword.setError(getString(R.string.error_password_mismatch));
            return;
        }

        showLoading(true);

        userRepository.register(email, password, name)
                .addOnCompleteListener(requireActivity(), task -> {
                    if (!isAdded() || binding == null) return;
                    showLoading(false);

                    if (task.isSuccessful()) {
                        // Logout ngay lập tức để không bị tự động vào Home khi khởi động lại
                        userRepository.logout();
                        Toast.makeText(requireContext(), getString(R.string.registration_success), Toast.LENGTH_LONG).show();
                        if (getActivity() instanceof AuthActivity) {
                            ((AuthActivity) getActivity()).showLoginFragment();
                        }
                    } else {
                        handleRegisterError(task.getException());
                    }
                });

        // Chỉnh sửa thời gian chờ  15 giây
        binding.getRoot().postDelayed(() -> {
            if (isAdded() && binding != null && binding.btnSignUp.getText().equals(getString(R.string.loading))) {
                showLoading(false);
                Toast.makeText(requireContext(), "Kết nối chậm, vui lòng thử lại hoặc kiểm tra mạng", Toast.LENGTH_SHORT).show();
            }
        }, 15000);
    }

    private void handleRegisterError(Exception e) {
        String message = getString(R.string.error_unknown);
        if (e instanceof FirebaseAuthUserCollisionException) {
            message = getString(R.string.error_email_already_in_use);
        } else if (e != null && e.getMessage() != null) {
            message = e.getMessage();
        }
        Toast.makeText(requireContext(), getString(R.string.registration_failed, message), Toast.LENGTH_LONG).show();
    }

    private void showLoading(boolean isLoading) {
        if (binding == null) return;
        binding.btnSignUp.setEnabled(!isLoading);
        binding.btnSignUp.setText(isLoading ? getString(R.string.loading) : getString(R.string.sign_up));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}