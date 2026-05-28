package vn.edu.dlu.ctk47c.engmastery.ui.auth;

import android.content.Intent;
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
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.data.repository.UserRepository;
import vn.edu.dlu.ctk47c.engmastery.databinding.FragmentLoginBinding;

public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private UserRepository userRepository;
    private GoogleSignInClient mGoogleSignInClient;
    private static final int RC_SIGN_IN = 9001;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // Sử dụng Singleton để đồng bộ dữ liệu và tiết kiệm bộ nhớ
        userRepository = UserRepository.getInstance();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(requireActivity(), gso);
        setupClickListeners();
    }

    private void setupClickListeners() {
        binding.btnLogin.setOnClickListener(v -> loginWithEmailPassword());
        binding.btnGoogleSignIn.setOnClickListener(v -> signInWithGoogle());
        binding.tvForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), ForgotPasswordActivity.class);
            startActivity(intent);
        });
        binding.tvSwitchToSignUp.setOnClickListener(v -> {
            if (getActivity() instanceof AuthActivity) {
                ((AuthActivity) getActivity()).showRegisterFragment();
            }
        });

        binding.cbShowPassword.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                binding.etPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            } else {
                binding.etPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            }
            binding.etPassword.setSelection(binding.etPassword.getText().length());
        });
    }

    private void loginWithEmailPassword() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            binding.etEmail.setError(getString(R.string.error_invalid_email));
            return;
        }
        if (TextUtils.isEmpty(password)) {
            binding.etPassword.setError(getString(R.string.error_enter_password));
            return;
        }

        showLoading(true);
        userRepository.login(email, password)
                .addOnCompleteListener(task -> {
                    showLoading(false);
                    if (task.isSuccessful()) {
                        if (isAdded() && getContext() != null) {
                            Toast.makeText(getContext(), getString(R.string.login_success), Toast.LENGTH_SHORT).show();
                            if (getActivity() instanceof AuthActivity) {
                                ((AuthActivity) getActivity()).navigateToMain();
                            }
                        }
                    } else {
                        if (isAdded() && getContext() != null) {
                            handleAuthError(getString(R.string.login_failed, ""), task.getException());
                        }
                    }
                });
    }

    private void signInWithGoogle() {
        showLoading(true);
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_SIGN_IN);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                if (account != null) {
                    firebaseAuthWithGoogle(account.getIdToken());
                }
            } catch (ApiException e) {
                showLoading(false);
                if (isAdded() && getContext() != null) {
                    Toast.makeText(getContext(), getString(R.string.google_sign_in_failed), Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        userRepository.loginWithGoogle(idToken)
                .addOnCompleteListener(task -> {
                    showLoading(false);
                    if (task.isSuccessful()) {
                        if (isAdded() && getContext() != null) {
                            Toast.makeText(getContext(), getString(R.string.google_sign_in_success), Toast.LENGTH_SHORT).show();
                            if (getActivity() instanceof AuthActivity) {
                                ((AuthActivity) getActivity()).navigateToMain();
                            }
                        }
                    } else {
                        if (isAdded() && getContext() != null) {
                            handleAuthError(getString(R.string.login_failed, ""), task.getException());
                        }
                    }
                });
    }

    private void handleAuthError(String prefix, Exception e) {
        String message = getString(R.string.error_unknown);
        if (e instanceof FirebaseAuthInvalidUserException) {
            message = getString(R.string.error_user_not_found);
        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
            message = getString(R.string.error_wrong_password);
        } else if (e != null && e.getMessage() != null) {
            if (e.getMessage().contains("CONFIGURATION_NOT_FOUND")) {
                message = getString(R.string.error_firebase_config);
            } else {
                message = e.getMessage();
            }
        }
        
        String fullMessage;
        if (prefix != null && !prefix.isEmpty() && !prefix.equals(getString(R.string.login_failed, ""))) {
            fullMessage = prefix + ": " + message;
        } else {
            fullMessage = getString(R.string.login_failed, message);
        }
        if (getContext() != null) {
            Toast.makeText(getContext(), fullMessage, Toast.LENGTH_LONG).show();
        }
    }

    private void showLoading(boolean isLoading) {
        if (binding == null) return;
        binding.btnLogin.setEnabled(!isLoading);
        binding.btnGoogleSignIn.setEnabled(!isLoading);
        binding.btnLogin.setText(isLoading ? getString(R.string.loading) : getString(R.string.login));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null; // Tránh rò rỉ bộ nhớ
    }
}