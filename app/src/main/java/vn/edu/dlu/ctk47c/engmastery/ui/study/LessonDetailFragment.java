package vn.edu.dlu.ctk47c.engmastery.ui.study;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.bumptech.glide.Glide;
import java.util.List;
import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.data.model.Lesson;
import vn.edu.dlu.ctk47c.engmastery.databinding.FragmentLessonDetailBinding;

public class LessonDetailFragment extends Fragment {

    private FragmentLessonDetailBinding binding;
    private LessonDetailViewModel viewModel;
    private String lessonId    = "";
    private String subjectId   = "";
    private String subjectName = "";
    private String lessonTitle = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLessonDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(LessonDetailViewModel.class);

        if (getArguments() != null) {
            lessonId    = getArguments().getString("lessonId",    "");
            subjectId   = getArguments().getString("subjectId",   "");
            subjectName = getArguments().getString("subjectName", "");
            lessonTitle = getArguments().getString("lessonTitle", "");
        }

        observeViewModel();
        if (!lessonId.isEmpty()) viewModel.loadLesson(lessonId);
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE));

        viewModel.getLesson().observe(getViewLifecycleOwner(), lesson -> {
            if (lesson == null) {
                binding.tvLessonTitle.setText("Không thể tải bài học");
                binding.tvLessonContent.setText("Vui lòng thử lại sau.");
                return;
            }
            renderLesson(lesson);
        });
    }

    private void renderLesson(Lesson lesson) {
        binding.tvLessonTitle.setText("Lesson " + lesson.getOrder() + ": " + lesson.getTitle());

        String content = lesson.getContent();
        binding.tvLessonContent.setText(
                content != null && !content.isEmpty() ? content : "Nội dung đang được cập nhật...");

        String imageUrl = lesson.getImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            binding.ivLessonImage.setVisibility(View.VISIBLE);
            Glide.with(this).load(imageUrl).centerCrop().into(binding.ivLessonImage);
        }

        List<String> examples = lesson.getExamples();
        if (examples != null && !examples.isEmpty()) {
            binding.cardExamples.setVisibility(View.VISIBLE);
            binding.llExamples.removeAllViews();
            for (int i = 0; i < examples.size(); i++) addExampleView(i + 1, examples.get(i));
        }

        binding.btnTakeQuiz.setOnClickListener(v -> onTakeQuizClicked(lesson));
    }

    private void addExampleView(int index, String example) {
        float density = getResources().getDisplayMetrics().density;
        int paddingV = (int)(8 * density), paddingH = (int)(12 * density);
        int marginBottom = (int)(8 * density), radius = (int)(8 * density);

        android.widget.FrameLayout container = new android.widget.FrameLayout(requireContext());
        android.widget.LinearLayout.LayoutParams params =
                new android.widget.LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, marginBottom);
        container.setLayoutParams(params);

        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        bg.setCornerRadius(radius);
        bg.setColor(0xFFFFECB3);
        container.setBackground(bg);
        container.setPadding(paddingH, paddingV, paddingH, paddingV);

        TextView tv = new TextView(requireContext());
        tv.setText(index + ".  " + example);
        tv.setTextColor(0xFF4E342E);
        tv.setTextSize(14f);
        tv.setTypeface(null, Typeface.ITALIC);
        tv.setLineSpacing(0, 1.4f);
        container.addView(tv);

        binding.llExamples.addView(container);
    }

    private void onTakeQuizClicked(Lesson lesson) {
        viewModel.markLessonCompleted(lessonId);

        // lessonNumericId = field "lessonId" trong Firestore lesson doc ("1","2","3","Test")
        // Đây là giá trị dùng để query questions collection
        String lessonNumericId = lesson.getLessonId() != null ? lesson.getLessonId() : "";

        Bundle args = new Bundle();
        args.putString("lessonId",        lessonId);       // Firestore doc ID (để reference)
        args.putString("subjectId",       subjectId);      // = skill ("grammar","vocabulary",...)
        args.putString("subjectName",     subjectName);
        args.putString("lessonNumericId", lessonNumericId);// "1"|"2"|"3"|"Test" — dùng query quiz
        args.putString("lessonTitle",     lessonTitle.isEmpty()
                ? (lesson.getTitle() != null ? lesson.getTitle() : "") : lessonTitle);

        Navigation.findNavController(requireView())
                .navigate(R.id.action_lessonDetail_to_quiz, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
