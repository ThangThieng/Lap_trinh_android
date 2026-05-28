package vn.edu.dlu.ctk47c.engmastery.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseUser;

import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.data.repository.UserRepository;
import vn.edu.dlu.ctk47c.engmastery.databinding.FragmentChangePasswordBinding;
import vn.edu.dlu.ctk47c.engmastery.ui.auth.AuthActivity;

public class ChangePasswordFragment extends Fragment {

    private FragmentChangePasswordBinding binding;
    private ChangePasswordViewModel viewModel;
    private UserRepository userRepository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentChangePasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(ChangePasswordViewModel.class);
        userRepository = UserRepository.getInstance();

        loadAvatar();
        setupClickListeners();
        observeViewModel();
    }

    private void loadAvatar() {
        FirebaseUser user = userRepository.getCurrentUser();
        if (user == null || binding == null) return;
        if (user.getPhotoUrl() != null) {
            Glide.with(this)
                    .load(user.getPhotoUrl())
                    .placeholder(R.drawable.ic_person_outline)
                    .circleCrop()
                    .into(binding.imgAvatar);
        }
    }

    private void setupClickListeners() {
        binding.btnBack.setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        binding.btnCancel.setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        binding.btnConfirm.setOnClickListener(v -> {
            String oldPwd = binding.etOldPassword.getText().toString();
            String newPwd = binding.etNewPassword.getText().toString();
            String confirmPwd = binding.etConfirmPassword.getText().toString();
            viewModel.changePassword(oldPwd, newPwd, confirmPwd);
        });

        binding.cbShowPassword.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                binding.etOldPassword.setTransformationMethod(
                        HideReturnsTransformationMethod.getInstance());
                binding.etNewPassword.setTransformationMethod(
                        HideReturnsTransformationMethod.getInstance());
                binding.etConfirmPassword.setTransformationMethod(
                        HideReturnsTransformationMethod.getInstance());
            } else {
                binding.etOldPassword.setTransformationMethod(
                        PasswordTransformationMethod.getInstance());
                binding.etNewPassword.setTransformationMethod(
                        PasswordTransformationMethod.getInstance());
                binding.etConfirmPassword.setTransformationMethod(
                        PasswordTransformationMethod.getInstance());
            }
            binding.etOldPassword.setSelection(binding.etOldPassword.getText().length());
            binding.etNewPassword.setSelection(binding.etNewPassword.getText().length());
            binding.etConfirmPassword.setSelection(binding.etConfirmPassword.getText().length());
        });

        binding.tvForgotPassword.setOnClickListener(v -> {
            FirebaseUser user = userRepository.getCurrentUser();
            if (user == null || user.getEmail() == null) return;
            userRepository.resetPassword(user.getEmail())
                    .addOnSuccessListener(unused ->
                            Toast.makeText(getContext(),
                                    R.string.reset_password_success, Toast.LENGTH_LONG).show())
                    .addOnFailureListener(e ->
                            Toast.makeText(getContext(),
                                    R.string.password_changed_failed, Toast.LENGTH_SHORT).show());
        });

        binding.btnLogout.setOnClickListener(v -> confirmLogout());
    }

    private void confirmLogout() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.confirm_logout_title)
                .setMessage(R.string.confirm_logout)
                .setPositiveButton(R.string.logout, (dialog, which) -> {
                    userRepository.logout();
                    Intent intent = new Intent(requireActivity(), AuthActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    requireActivity().finish();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void observeViewModel() {
        viewModel.getChangeState().observe(getViewLifecycleOwner(), state -> {
            if (binding == null) return;
            switch (state) {
                case LOADING:
                    binding.progressBar.setVisibility(View.VISIBLE);
                    binding.btnConfirm.setEnabled(false);
                    binding.btnCancel.setEnabled(false);
                    break;
                case SUCCESS:
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnConfirm.setEnabled(true);
                    binding.btnCancel.setEnabled(true);
                    Toast.makeText(getContext(),
                            R.string.password_changed_success, Toast.LENGTH_SHORT).show();
                    viewModel.resetState();
                    Navigation.findNavController(requireView()).navigateUp();
                    break;
                case ERROR:
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnConfirm.setEnabled(true);
                    binding.btnCancel.setEnabled(true);
                    viewModel.resetState();
                    break;
                case IDLE:
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnConfirm.setEnabled(true);
                    binding.btnCancel.setEnabled(true);
                    break;
            }
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg == null || getContext() == null) return;
            switch (msg) {
                case "old_empty":
                    Toast.makeText(getContext(),
                            R.string.error_old_password_empty, Toast.LENGTH_SHORT).show();
                    break;
                case "new_empty":
                    Toast.makeText(getContext(),
                            R.string.error_new_password_empty, Toast.LENGTH_SHORT).show();
                    break;
                case "new_short":
                    Toast.makeText(getContext(),
                            R.string.error_new_password_short, Toast.LENGTH_SHORT).show();
                    break;
                case "confirm_empty":
                    Toast.makeText(getContext(),
                            R.string.error_confirm_password_empty, Toast.LENGTH_SHORT).show();
                    break;
                case "not_match":
                    Toast.makeText(getContext(),
                            R.string.error_passwords_not_match, Toast.LENGTH_SHORT).show();
                    break;
                case "same_password":
                    Toast.makeText(getContext(),
                            R.string.error_same_password, Toast.LENGTH_SHORT).show();
                    break;
                case "wrong_old_password":
                    Toast.makeText(getContext(),
                            R.string.error_wrong_old_password, Toast.LENGTH_SHORT).show();
                    break;
                default:
                    Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                    break;
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
