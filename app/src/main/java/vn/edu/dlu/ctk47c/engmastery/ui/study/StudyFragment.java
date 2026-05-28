package vn.edu.dlu.ctk47c.engmastery.ui.study;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;
import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.data.local.SubjectDataSource;
import vn.edu.dlu.ctk47c.engmastery.databinding.FragmentStudyBinding;
import vn.edu.dlu.ctk47c.engmastery.ui.home.SubjectAdapter;

public class StudyFragment extends Fragment {

    private FragmentStudyBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentStudyBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupSubjects();
    }

    private void setupSubjects() {
        SubjectAdapter adapter = new SubjectAdapter(subject -> {
            Bundle args = new Bundle();
            args.putString("subjectId", subject.getId());
            args.putString("subjectName", subject.getTitle());
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_study_to_subjectLessons, args);
        });
        binding.rvSubjects.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvSubjects.setAdapter(adapter);
        adapter.submitList(SubjectDataSource.getSubjects());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
