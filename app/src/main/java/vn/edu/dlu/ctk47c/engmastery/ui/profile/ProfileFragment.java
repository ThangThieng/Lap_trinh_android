package vn.edu.dlu.ctk47c.engmastery.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import vn.edu.dlu.ctk47c.engmastery.databinding.FragmentProfileBinding;
import vn.edu.dlu.ctk47c.engmastery.ui.auth.AuthActivity;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;
    private UserRepository userRepository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        userRepository = UserRepository.getInstance();

        loadAvatarFromAuth();
        observeViewModel();
        setupClickListeners();
        viewModel.loadProfile();
    }

    private void loadAvatarFromAuth() {
        FirebaseUser user = userRepository.getCurrentUser();
        if (user == null || binding == null) return;
        binding.tvEmail.setText(user.getEmail());
        if (user.getPhotoUrl() != null) {
            Glide.with(this)
                    .load(user.getPhotoUrl())
                    .placeholder(R.drawable.ic_person_outline)
                    .circleCrop()
                    .into(binding.imgAvatar);
        }
    }

    private void observeViewModel() {
        viewModel.getDisplayName().observe(getViewLifecycleOwner(), name ->
                binding.tvName.setText(name));

        viewModel.getStats().observe(getViewLifecycleOwner(), stats -> {
            if (stats == null) return;
            binding.tvTotalPoints.setText(String.valueOf(stats.bestScore));
            binding.tvQuizCount.setText(String.valueOf(stats.totalQuizzes));
            binding.tvRank.setText(stats.rank);
            binding.tvRank.setTextColor(stats.rankColor);
        });
    }

    private void setupClickListeners() {
        if (binding == null) return;
        binding.itemEditProfile.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_profile_to_editProfile));
        binding.itemChangePassword.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_profile_to_changePassword));
        binding.itemAboutUs.setOnClickListener(v -> showAboutUsDialog());
        binding.btnLogout.setOnClickListener(v -> confirmLogout());
    }

    private void showAboutUsDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("About Us")
                .setMessage(getString(R.string.about_us_content))
                .setPositiveButton("Đóng", null)
                .show();
    }

    private void confirmLogout() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Đăng xuất")
                .setMessage("Bạn có chắc muốn đăng xuất không?")
                .setPositiveButton("Đăng xuất", (dialog, which) -> {
                    userRepository.logout();
                    Intent intent = new Intent(requireActivity(), AuthActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    requireActivity().finish();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
