package vn.edu.dlu.ctk47c.engmastery.ui.quiz;

import android.content.res.AssetFileDescriptor;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.data.model.QuizQuestion;
import vn.edu.dlu.ctk47c.engmastery.databinding.FragmentQuizTakingBinding;
import vn.edu.dlu.ctk47c.engmastery.util.QuestionSnapshotUtil;

public class QuizTakingFragment extends Fragment {

    private FragmentQuizTakingBinding binding;
    private QuizViewModel viewModel;
    private int currentIndex = 0;

    // Nhận từ navigation args
    private String lessonId        = "";
    private String subjectId       = "";   // = skill ("grammar", "vocabulary", ...)
    private String lessonTitle     = "";
    private String subjectName     = "";
    private String lessonNumericId = "";   // "1" | "2" | "3" | "Test"

    private static final int COLOR_DEFAULT_BG      = Color.WHITE;
    private static final int COLOR_SELECTED_BG     = Color.parseColor("#E3F2FD");

    // Audio
    private MediaPlayer mediaPlayer;
    private boolean audioPrepared = false;
    private boolean audioPlaying  = false;
    private String  audioLoadedUrl = "";
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // Writing answers (giữ trong fragment vì view-only, không cần submit lên server)
    private final Map<Integer, String> writingAnswers = new HashMap<>();
    private TextWatcher writingWatcher;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentQuizTakingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(QuizViewModel.class);

        if (getArguments() != null) {
            lessonId        = getArguments().getString("lessonId",        "");
            subjectId       = getArguments().getString("subjectId",       "");
            lessonTitle     = getArguments().getString("lessonTitle",     "");
            subjectName     = getArguments().getString("subjectName",     "");
            lessonNumericId = getArguments().getString("lessonNumericId", "");
        }

        viewModel.init(lessonId, lessonTitle, subjectId, subjectName, lessonNumericId);
        setupButtonListeners();
        observeViewModel();

        // Chỉ load nếu chưa có data (tránh reload khi rotate screen)
        if (viewModel.getQuestions().getValue() == null) {
            viewModel.loadQuestions(subjectId, lessonNumericId);
        }
    }

    private void setupButtonListeners() {
        binding.cardA.setOnClickListener(v -> selectOption("A"));
        binding.cardB.setOnClickListener(v -> selectOption("B"));
        binding.cardC.setOnClickListener(v -> selectOption("C"));
        binding.cardD.setOnClickListener(v -> selectOption("D"));
        binding.btnPrevious.setOnClickListener(v -> navigate(-1));
        binding.btnNext.setOnClickListener(v -> navigate(1));
        binding.btnSubmit.setOnClickListener(v -> confirmAndSubmit());

        binding.btnAudioPlay.setOnClickListener(v -> toggleAudio());

        binding.btnShowSample.setOnClickListener(v -> {
            boolean visible = binding.cardSample.getVisibility() == View.VISIBLE;
            binding.cardSample.setVisibility(visible ? View.GONE : View.VISIBLE);
            binding.btnShowSample.setText(visible ? "Show sample answer" : "Hide sample answer");
        });
    }

    private void observeViewModel() {
        viewModel.getTimerText().observe(getViewLifecycleOwner(), text ->
                binding.tvTimer.setText(text));

        viewModel.getTimerWarning().observe(getViewLifecycleOwner(), warning ->
                binding.tvTimer.setTextColor(warning ? Color.RED : Color.parseColor("#1E88E5")));

        viewModel.getQuestions().observe(getViewLifecycleOwner(), questions -> {
            if (questions != null && !questions.isEmpty()) {
                currentIndex = 0;
                showQuestion(questions, 0);
            }
        });

        viewModel.getLoadError().observe(getViewLifecycleOwner(), err -> {
            if (err == null || err.isEmpty() || binding == null) return;
            new AlertDialog.Builder(requireContext())
                    .setTitle("Không tải được câu hỏi")
                    .setMessage(err + "\n\nQuay lại bài học?")
                    .setPositiveButton("Quay lại", (d, w) -> {
                        if (getView() != null) {
                            Navigation.findNavController(requireView()).popBackStack();
                        }
                    })
                    .setNegativeButton("Đóng", null)
                    .setCancelable(false)
                    .show();
        });

        viewModel.getQuizResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;

            String questionsJson = QuestionSnapshotUtil.questionsToJson(
                    viewModel.getQuestions().getValue());
            String answersJson   = QuestionSnapshotUtil.answersToJson(
                    viewModel.getSelectedAnswers());

            Bundle args = new Bundle();
            args.putInt("score",              result.score);
            args.putInt("correctCount",       result.correctCount);
            args.putInt("totalQuestions",     result.totalQuestions);
            args.putLong("timeTakenSeconds",  result.timeTakenSeconds);
            args.putString("resultsStr",      result.resultsStr);
            args.putString("lessonId",        lessonId);
            args.putString("subjectId",       subjectId);
            args.putString("lessonTitle",     lessonTitle);
            args.putString("subjectName",     subjectName);
            args.putString("lessonNumericId", lessonNumericId);
            args.putString("questionsJson",   questionsJson);
            args.putString("selectedAnswersJson", answersJson);
            args.putBoolean("reviewMode",     false);
            if (binding != null) {
                Navigation.findNavController(requireView())
                        .navigate(R.id.action_quiz_to_quizResult, args);
            }
        });
    }

    private void showQuestion(List<QuizQuestion> questions, int index) {
        if (binding == null || index < 0 || index >= questions.size()) return;

        // Lưu writing answer của câu hiện tại trước khi chuyển
        saveWritingAnswerForIndex(currentIndex);

        currentIndex = index;
        QuizQuestion q = questions.get(index);
        int total = questions.size();

        binding.tvProgressLabel.setText("Question " + (index + 1) + "/" + total);
        binding.progressQuiz.setProgress((int)(((float)(index + 1) / total) * 100));
        binding.tvQuestion.setText(q.getQuestionText());

        boolean isWriting = "writing_prompt".equalsIgnoreCase(q.getQuestionType());

        // Reading passage
        String passage = q.getPassageText();
        if (passage != null && !passage.trim().isEmpty()) {
            binding.cardPassage.setVisibility(View.VISIBLE);
            binding.tvPassage.setText(passage);
        } else {
            binding.cardPassage.setVisibility(View.GONE);
        }

        // Listening audio
        configureAudioPlayerFor(q);

        // 4-option cards (chỉ hiện cho multiple_choice có options)
        boolean hasOptions = !isWriting
                && q.getOptions() != null && !q.getOptions().isEmpty()
                && q.getOptionText("A") != null && !q.getOptionText("A").isEmpty();
        int optVis = hasOptions ? View.VISIBLE : View.GONE;
        binding.cardA.setVisibility(optVis);
        binding.cardB.setVisibility(optVis);
        binding.cardC.setVisibility(optVis);
        binding.cardD.setVisibility(optVis);
        if (hasOptions) {
            binding.tvOptionA.setText(q.getOptionText("A"));
            binding.tvOptionB.setText(q.getOptionText("B"));
            binding.tvOptionC.setText(q.getOptionText("C"));
            binding.tvOptionD.setText(q.getOptionText("D"));
        }

        // Writing panel
        if (isWriting) {
            binding.layoutWriting.setVisibility(View.VISIBLE);
            String wl = q.getWordLimit();
            binding.tvWordLimit.setText("Word limit: " + (wl != null && !wl.isEmpty() ? wl : "—"));
            String rubric = q.getRubric();
            if (rubric != null && !rubric.isEmpty()) {
                binding.tvRubric.setVisibility(View.VISIBLE);
                binding.tvRubric.setText("Tiêu chí: " + rubric);
            } else {
                binding.tvRubric.setVisibility(View.GONE);
            }

            String sample = q.getSampleAnswer();
            if (sample != null && !sample.isEmpty()) {
                binding.btnShowSample.setVisibility(View.VISIBLE);
                binding.tvSample.setText(sample);
            } else {
                binding.btnShowSample.setVisibility(View.GONE);
                binding.tvSample.setText("(Chưa có đáp án mẫu cho câu này.)");
            }
            binding.cardSample.setVisibility(View.GONE);
            binding.btnShowSample.setText("Show sample answer");

            // Bind EditText cho câu này (gỡ watcher cũ, set text, gắn watcher mới)
            if (writingWatcher != null) {
                binding.etWritingAnswer.removeTextChangedListener(writingWatcher);
            }
            String existing = writingAnswers.getOrDefault(index, "");
            binding.etWritingAnswer.setText(existing);
            writingWatcher = new SimpleTextWatcher(text -> writingAnswers.put(currentIndex, text));
            binding.etWritingAnswer.addTextChangedListener(writingWatcher);
        } else {
            binding.layoutWriting.setVisibility(View.GONE);
        }

        String[] answers = viewModel.getSelectedAnswers();
        String currentAnswer = (answers != null && index < answers.length) ? answers[index] : null;
        applyOptionStyles(currentAnswer);

        boolean isLast = (index == total - 1);
        binding.btnPrevious.setEnabled(index > 0);
        binding.btnPrevious.setAlpha(index > 0 ? 1f : 0.4f);
        binding.btnNext.setEnabled(!isLast);
        binding.btnNext.setAlpha(!isLast ? 1f : 0.4f);
    }

    private void saveWritingAnswerForIndex(int index) {
        if (binding == null) return;
        if (binding.layoutWriting.getVisibility() != View.VISIBLE) return;
        Editable e = binding.etWritingAnswer.getText();
        writingAnswers.put(index, e == null ? "" : e.toString());
    }

    // ─── AUDIO ──────────────────────────────────────────────────────────────

    private void configureAudioPlayerFor(QuizQuestion q) {
        String url = q.getAudioUrl();
        boolean isListening = "listening".equalsIgnoreCase(q.getSkill());

        if (url != null && !url.trim().isEmpty()) {
            binding.cardAudio.setVisibility(View.VISIBLE);
            binding.btnAudioPlay.setVisibility(View.VISIBLE);
            binding.tvAudioUrl.setText("Listen to the audio, then answer.");
            prepareAudio(url.trim());
        } else if (isListening) {
            // Listening lesson nhưng chưa có URL → hiện hướng dẫn
            binding.cardAudio.setVisibility(View.VISIBLE);
            binding.btnAudioPlay.setVisibility(View.GONE);
            binding.tvAudioUrl.setText("Audio chưa được upload. Đọc hướng dẫn trong "
                    + "seed/AUDIO_GUIDE.md để thêm URL audio.");
            releaseAudio();
        } else {
            binding.cardAudio.setVisibility(View.GONE);
            releaseAudio();
        }
    }

    private void prepareAudio(String url) {
        if (url.equals(audioLoadedUrl) && mediaPlayer != null) {
            // Cùng URL với câu trước → giữ player. Reset state để cho phép play lại từ đầu.
            audioPlaying = false;
            try { mediaPlayer.seekTo(0); } catch (IllegalStateException ignored) {}
            binding.btnAudioPlay.setText("▶  Play");
            return;
        }

        releaseAudio();
        audioLoadedUrl = url;
        audioPlaying = false;
        audioPrepared = false;
        binding.btnAudioPlay.setText("Loading…");
        binding.btnAudioPlay.setEnabled(false);

        mediaPlayer = new MediaPlayer();
        try {
            // URL có thể là:
            //   - HTTPS (Firebase Storage)            → setDataSource(Context, Uri)
            //   - "/audio/..." (assets local trong APK) → mở qua AssetFileDescriptor
            //   - "file:///..." hoặc đường dẫn tuyệt đối → để Uri.parse xử lý
            if (url.startsWith("/audio/") || url.startsWith("audio/")) {
                String assetPath = url.startsWith("/") ? url.substring(1) : url;
                AssetFileDescriptor afd =
                        requireContext().getAssets().openFd(assetPath);
                mediaPlayer.setDataSource(afd.getFileDescriptor(),
                        afd.getStartOffset(), afd.getLength());
                afd.close();
            } else {
                mediaPlayer.setDataSource(requireContext(), Uri.parse(url));
            }
            mediaPlayer.setOnPreparedListener(mp -> {
                audioPrepared = true;
                mainHandler.post(() -> {
                    if (binding == null) return;
                    binding.btnAudioPlay.setEnabled(true);
                    binding.btnAudioPlay.setText("▶  Play");
                });
            });
            mediaPlayer.setOnCompletionListener(mp -> {
                audioPlaying = false;
                mainHandler.post(() -> {
                    if (binding == null) return;
                    binding.btnAudioPlay.setText("▶  Replay");
                });
            });
            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                mainHandler.post(() -> {
                    if (binding == null) return;
                    binding.btnAudioPlay.setEnabled(false);
                    binding.btnAudioPlay.setText("Audio unavailable");
                });
                return true;
            });
            mediaPlayer.prepareAsync();
        } catch (Exception ex) {
            if (binding != null) {
                binding.btnAudioPlay.setEnabled(false);
                binding.btnAudioPlay.setText("Audio error");
            }
        }
    }

    private void toggleAudio() {
        if (mediaPlayer == null || !audioPrepared) return;
        try {
            if (audioPlaying) {
                mediaPlayer.pause();
                audioPlaying = false;
                binding.btnAudioPlay.setText("▶  Resume");
            } else {
                mediaPlayer.start();
                audioPlaying = true;
                binding.btnAudioPlay.setText("⏸  Pause");
            }
        } catch (IllegalStateException ignored) {}
    }

    private void releaseAudio() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) mediaPlayer.stop();
            } catch (IllegalStateException ignored) {}
            mediaPlayer.release();
            mediaPlayer = null;
        }
        audioPrepared = false;
        audioPlaying = false;
        audioLoadedUrl = "";
    }

    // ─── SUBMIT ─────────────────────────────────────────────────────────────

    private void confirmAndSubmit() {
        if (viewModel.isSubmitted()) return;
        saveWritingAnswerForIndex(currentIndex);

        String[] answers = viewModel.getSelectedAnswers();
        List<QuizQuestion> qs = viewModel.getQuestions().getValue();
        int total = (answers != null) ? answers.length : 0;
        int unanswered = 0;
        if (qs != null) {
            for (int i = 0; i < qs.size(); i++) {
                QuizQuestion q = qs.get(i);
                boolean isWriting = "writing_prompt".equalsIgnoreCase(q.getQuestionType());
                if (isWriting) {
                    String w = writingAnswers.getOrDefault(i, "");
                    if (w.trim().isEmpty()) unanswered++;
                } else {
                    if (answers == null || i >= answers.length || answers[i] == null) unanswered++;
                }
            }
        }

        if (unanswered > 0) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Submit Quiz?")
                    .setMessage("Bạn còn " + unanswered + " câu chưa trả lời. Vẫn nộp bài?")
                    .setPositiveButton("Submit", (d, w) -> doSubmit())
                    .setNegativeButton("Cancel", null)
                    .show();
        } else {
            doSubmit();
        }
    }

    private void doSubmit() {
        if (binding == null) return;
        binding.btnPrevious.setEnabled(false);
        binding.btnNext.setEnabled(false);
        binding.btnSubmit.setEnabled(false);
        releaseAudio();
        viewModel.submitQuiz(writingAnswers);
    }

    private void selectOption(String optionKey) {
        if (viewModel.isSubmitted()) return;
        viewModel.selectAnswer(currentIndex, optionKey);
        applyOptionStyles(optionKey);
    }

    private void applyOptionStyles(String selected) {
        String[] keys = {"A", "B", "C", "D"};
        CardView[] cards = {binding.cardA, binding.cardB, binding.cardC, binding.cardD};
        for (int i = 0; i < 4; i++) {
            boolean isSelected = keys[i].equals(selected);
            cards[i].setCardBackgroundColor(isSelected ? COLOR_SELECTED_BG : COLOR_DEFAULT_BG);
            cards[i].setCardElevation(isSelected ? 4f : 1f);
        }
    }

    private void navigate(int direction) {
        List<QuizQuestion> qs = viewModel.getQuestions().getValue();
        if (qs == null) return;
        int next = currentIndex + direction;
        if (next >= 0 && next < qs.size()) showQuestion(qs, next);
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mediaPlayer != null && audioPlaying) {
            try { mediaPlayer.pause(); } catch (IllegalStateException ignored) {}
            audioPlaying = false;
            if (binding != null) binding.btnAudioPlay.setText("▶  Resume");
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        releaseAudio();
        binding = null;
    }

    // ─── Helper TextWatcher ────────────────────────────────────────────────

    private interface TextChangedCb { void onChanged(String text); }
    private static class SimpleTextWatcher implements TextWatcher {
        private final TextChangedCb cb;
        SimpleTextWatcher(TextChangedCb cb) { this.cb = cb; }
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
        @Override public void afterTextChanged(Editable s) { cb.onChanged(s == null ? "" : s.toString()); }
    }
}
