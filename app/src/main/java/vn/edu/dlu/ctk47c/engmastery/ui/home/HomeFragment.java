package vn.edu.dlu.ctk47c.engmastery.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;
import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.databinding.FragmentHomeBinding;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private SubjectAdapter subjectAdapter;
    private HomeViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        setupRecyclerView();
        observeViewModel();
        viewModel.loadData();
    }

    private void setupRecyclerView() {
        subjectAdapter = new SubjectAdapter(subject -> {
            Bundle args = new Bundle();
            args.putString("subjectId", subject.getId());
            args.putString("subjectName", subject.getTitle());
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_home_to_subjectLessons, args);
        });
        binding.rvSubjects.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvSubjects.setAdapter(subjectAdapter);
    }

    private void observeViewModel() {
        viewModel.getGreeting().observe(getViewLifecycleOwner(), name ->
                binding.tvGreeting.setText(name));

        viewModel.getLessonsCompleted().observe(getViewLifecycleOwner(), completed -> {
            binding.progressLessons.setProgressCompat(completed, true);
            binding.tvLessonsCompleted.setText(completed + "/50");
        });

        viewModel.getSubjects().observe(getViewLifecycleOwner(), subjects ->
                subjectAdapter.submitList(subjects));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
