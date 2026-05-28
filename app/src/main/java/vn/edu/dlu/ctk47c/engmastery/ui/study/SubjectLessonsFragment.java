package vn.edu.dlu.ctk47c.engmastery.ui.study;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.databinding.FragmentSubjectLessonsBinding;

public class SubjectLessonsFragment extends Fragment {

    private FragmentSubjectLessonsBinding binding;
    private LessonAdapter lessonAdapter;
    private LessonsViewModel viewModel;
    private String subjectId;
    private String subjectName;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSubjectLessonsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(LessonsViewModel.class);

        if (getArguments() != null) {
            subjectId   = getArguments().getString("subjectId", "");
            subjectName = getArguments().getString("subjectName", "Bài học");
        }

        setupRecyclerView();
        observeViewModel();
        viewModel.loadLessons(subjectId);
    }

    private void setupRecyclerView() {
        lessonAdapter = new LessonAdapter(lesson -> {
            Bundle args = new Bundle();
            args.putString("lessonId",    lesson.getId());
            args.putString("subjectId",   subjectId);
            args.putString("subjectName", subjectName);
            args.putString("lessonTitle", "Lesson " + lesson.getOrder() + ": " + lesson.getTitle());
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_subjectLessons_to_lessonDetail, args);
        });
        binding.rvLessons.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvLessons.setAdapter(lessonAdapter);
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE));

        viewModel.getLessons().observe(getViewLifecycleOwner(), lessons -> {
            if (lessons.isEmpty()) {
                binding.layoutEmpty.setVisibility(View.VISIBLE);
            } else {
                binding.layoutEmpty.setVisibility(View.GONE);
                lessonAdapter.submitList(lessons);
            }
        });

        viewModel.getCompletedLessons().observe(getViewLifecycleOwner(),
                completed -> lessonAdapter.setCompletedIds(completed));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
