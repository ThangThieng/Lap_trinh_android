package vn.edu.dlu.ctk47c.engmastery.ui.profile;

import android.app.DatePickerDialog;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.data.model.UserProfile;
import vn.edu.dlu.ctk47c.engmastery.data.repository.UserRepository;
import vn.edu.dlu.ctk47c.engmastery.databinding.FragmentEditProfileBinding;

public class EditProfileFragment extends Fragment {

    private FragmentEditProfileBinding binding;
    private EditProfileViewModel viewModel;
    private UserRepository userRepository;
    private final Calendar calendar = Calendar.getInstance();

    private final ActivityResultLauncher<String> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && binding != null) {
                    binding.imgAvatar.setImageURI(uri);
                    viewModel.uploadAvatar(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentEditProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(EditProfileViewModel.class);
        userRepository = UserRepository.getInstance();

        loadCurrentUserHeader();
        setupClickListeners();
        setupGenderCheckboxes();
        observeViewModel();
        viewModel.loadProfile();
    }

    private void loadCurrentUserHeader() {
        FirebaseUser user = userRepository.getCurrentUser();
        if (user == null || binding == null) return;

        binding.tvHeaderEmail.setText(user.getEmail());
        String name = user.getDisplayName();
        binding.tvHeaderName.setText(name != null && !name.isEmpty() ? name : "Tên người dùng");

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

        binding.btnChangeAvatar.setOnClickListener(v ->
                imagePickerLauncher.launch("image/*"));

        binding.layoutDateOfBirth.setOnClickListener(v -> showDatePicker());

        binding.btnSave.setOnClickListener(v -> saveProfile());
    }

    private void setupGenderCheckboxes() {
        CompoundButton.OnCheckedChangeListener listener = (buttonView, isChecked) -> {
            if (!isChecked) return;
            if (buttonView.getId() == R.id.cb_male) {
                binding.cbFemale.setChecked(false);
                binding.cbOther.setChecked(false);
            } else if (buttonView.getId() == R.id.cb_female) {
                binding.cbMale.setChecked(false);
                binding.cbOther.setChecked(false);
            } else if (buttonView.getId() == R.id.cb_other) {
                binding.cbMale.setChecked(false);
                binding.cbFemale.setChecked(false);
            }
        };
        binding.cbMale.setOnCheckedChangeListener(listener);
        binding.cbFemale.setOnCheckedChangeListener(listener);
        binding.cbOther.setOnCheckedChangeListener(listener);
    }

    private void showDatePicker() {
        new DatePickerDialog(requireContext(),
                (view, year, month, dayOfMonth) -> {
                    calendar.set(year, month, dayOfMonth);
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                    binding.tvDateOfBirth.setText(sdf.format(calendar.getTime()));
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void saveProfile() {
        String name = binding.etFullName.getText().toString().trim();
        String dob = binding.tvDateOfBirth.getText().toString().trim();
        String gender = getSelectedGender();

        viewModel.saveProfile(name, dob.isEmpty() ? null : dob, gender);
    }

    private String getSelectedGender() {
        if (binding.cbMale.isChecked()) return "male";
        if (binding.cbFemale.isChecked()) return "female";
        if (binding.cbOther.isChecked()) return "other";
        return null;
    }

    private void setGenderCheckbox(String gender) {
        if (gender == null) return;
        switch (gender) {
            case "male":
                binding.cbMale.setChecked(true);
                break;
            case "female":
                binding.cbFemale.setChecked(true);
                break;
            case "other":
                binding.cbOther.setChecked(true);
                break;
        }
    }

    private void observeViewModel() {
        viewModel.getProfile().observe(getViewLifecycleOwner(), this::populateForm);

        viewModel.getSaveState().observe(getViewLifecycleOwner(), state -> {
            if (binding == null) return;
            switch (state) {
                case LOADING:
                    binding.progressBar.setVisibility(View.VISIBLE);
                    binding.btnSave.setEnabled(false);
                    break;
                case SUCCESS:
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnSave.setEnabled(true);
                    Toast.makeText(getContext(),
                            R.string.profile_updated_success, Toast.LENGTH_SHORT).show();
                    viewModel.resetState();
                    Navigation.findNavController(requireView()).navigateUp();
                    break;
                case ERROR:
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnSave.setEnabled(true);
                    viewModel.resetState();
                    break;
                case IDLE:
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnSave.setEnabled(true);
                    break;
            }
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg == null || binding == null) return;
            if ("name_empty".equals(msg)) {
                Toast.makeText(getContext(),
                        R.string.error_name_empty, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getAvatarState().observe(getViewLifecycleOwner(), state -> {
            if (binding == null) return;
            switch (state) {
                case LOADING:
                    binding.progressBar.setVisibility(View.VISIBLE);
                    break;
                case SUCCESS:
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(),
                            R.string.avatar_updated, Toast.LENGTH_SHORT).show();
                    viewModel.resetState();
                    break;
                case ERROR:
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(),
                            R.string.avatar_update_failed, Toast.LENGTH_SHORT).show();
                    viewModel.resetState();
                    break;
                case IDLE:
                    break;
            }
        });

        viewModel.getAvatarUrl().observe(getViewLifecycleOwner(), url -> {
            if (url != null && binding != null) {
                Glide.with(this)
                        .load(url)
                        .placeholder(R.drawable.ic_person_outline)
                        .circleCrop()
                        .into(binding.imgAvatar);
            }
        });
    }

    private void populateForm(UserProfile profile) {
        if (profile == null || binding == null) return;

        if (profile.getName() != null) {
            binding.etFullName.setText(profile.getName());
            binding.tvHeaderName.setText(profile.getName());
        }
        if (profile.getEmail() != null) {
            binding.etEmail.setText(profile.getEmail());
            binding.tvHeaderEmail.setText(profile.getEmail());
        }
        if (profile.getDateOfBirth() != null) {
            binding.tvDateOfBirth.setText(profile.getDateOfBirth());
        }
        if (profile.getAvatarUrl() != null && !profile.getAvatarUrl().isEmpty()) {
            Glide.with(this)
                    .load(profile.getAvatarUrl())
                    .placeholder(R.drawable.ic_person_outline)
                    .circleCrop()
                    .into(binding.imgAvatar);
        }
        setGenderCheckbox(profile.getGender());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
