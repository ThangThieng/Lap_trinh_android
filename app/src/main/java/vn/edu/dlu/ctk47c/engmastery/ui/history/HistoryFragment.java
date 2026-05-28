package vn.edu.dlu.ctk47c.engmastery.ui.history;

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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.util.ArrayList;
import java.util.List;
import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.data.model.HistoryItem;
import vn.edu.dlu.ctk47c.engmastery.databinding.FragmentHistoryBinding;

public class HistoryFragment extends Fragment {

    private FragmentHistoryBinding binding;
    private HistoryAdapter adapter;
    private HistoryViewModel viewModel;
    private List<HistoryItem> allItems = new ArrayList<>();
    private String currentFilter = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(HistoryViewModel.class);

        setupRecyclerView();
        setupChipFilter();
        observeViewModel();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            viewModel.loadHistory(user.getUid());
        } else {
            showEmpty();
        }
    }

    private void setupRecyclerView() {
        adapter = new HistoryAdapter();
        adapter.setOnItemClickListener(this::openReview);
        binding.rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHistory.setAdapter(adapter);
    }

    /**
     * Mở lại bài làm cũ ở chế độ review: dùng QuizResultFragment với reviewMode=true,
     * truyền lại snapshot câu hỏi + đáp án người dùng đã chọn.
     */
    private void openReview(HistoryItem item) {
        if (item == null) return;
        Bundle args = new Bundle();
        args.putInt("score",                item.getScore());
        args.putInt("correctCount",         item.getCorrectCount());
        args.putInt("totalQuestions",       item.getTotalQuestions());
        args.putLong("timeTakenSeconds",    item.getTimeTakenSeconds());
        args.putString("resultsStr",        ""); // sẽ được suy ra từ snapshot
        args.putString("lessonId",          item.getLessonId() != null ? item.getLessonId() : "");
        args.putString("subjectId",         item.getSubjectId() != null ? item.getSubjectId() : "");
        args.putString("lessonTitle",       item.getLessonTitle() != null ? item.getLessonTitle() : "");
        args.putString("subjectName",       item.getSubjectName() != null ? item.getSubjectName() : "");
        args.putString("lessonNumericId",   "");
        args.putString("questionsJson",     item.getQuestionsJson() != null ? item.getQuestionsJson() : "");
        args.putString("selectedAnswersJson", item.getSelectedAnswersJson() != null ? item.getSelectedAnswersJson() : "");
        args.putBoolean("reviewMode",       true);

        Navigation.findNavController(requireView())
                .navigate(R.id.action_history_to_quizResult, args);
    }

    private void setupChipFilter() {
        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if      (id == R.id.chip_all)        currentFilter = "";
            else if (id == R.id.chip_grammar)    currentFilter = "grammar";
            else if (id == R.id.chip_vocabulary) currentFilter = "vocabulary";
            else if (id == R.id.chip_reading)    currentFilter = "reading";
            else if (id == R.id.chip_writing)    currentFilter = "writing";
            else if (id == R.id.chip_listening)  currentFilter = "listening";
            else if (id == R.id.chip_speaking)   currentFilter = "speaking";
            else currentFilter = "";
            applyFilter();
        });
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE));

        viewModel.getHistoryItems().observe(getViewLifecycleOwner(), items -> {
            allItems = new ArrayList<>(items);
            if (items.isEmpty()) {
                showEmpty();
            } else {
                binding.layoutEmptyHistory.setVisibility(View.GONE);
                binding.rvHistory.setVisibility(View.VISIBLE);
                applyFilter();
            }
        });
    }

    private void applyFilter() {
        List<HistoryItem> filtered;
        if (currentFilter.isEmpty()) {
            filtered = new ArrayList<>(allItems);
        } else {
            filtered = new ArrayList<>();
            for (HistoryItem item : allItems) {
                if (currentFilter.equalsIgnoreCase(item.getSubjectId())) filtered.add(item);
            }
        }
        adapter.submitList(filtered);
        boolean empty = filtered.isEmpty();
        binding.layoutEmptyHistory.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvHistory.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void showEmpty() {
        if (binding == null) return;
        binding.layoutEmptyHistory.setVisibility(View.VISIBLE);
        binding.rvHistory.setVisibility(View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
