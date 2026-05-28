package vn.edu.dlu.ctk47c.engmastery.ui.quiz;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.data.model.QuizQuestion;
import vn.edu.dlu.ctk47c.engmastery.databinding.FragmentQuizResultBinding;
import vn.edu.dlu.ctk47c.engmastery.util.QuestionSnapshotUtil;

public class QuizResultFragment extends Fragment {

    private FragmentQuizResultBinding binding;

    private List<QuizQuestion> snapshot = new ArrayList<>();
    private String[] selectedAnswers = new String[0];
    private boolean showAllInDetail = false;     // false = chỉ hiện câu sai
    private boolean reviewMode = false;          // true khi mở từ History

    private static final int COLOR_GREEN_BG = 0xFFE8F5E9;
    private static final int COLOR_GREEN_BORDER = 0xFF66BB6A;
    private static final int COLOR_RED_BG = 0xFFFFEBEE;
    private static final int COLOR_RED_BORDER = 0xFFEF5350;
    private static final int COLOR_GRAY_BG = 0xFFF5F5F5;
    private static final int COLOR_GRAY_BORDER = 0xFFE0E0E0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentQuizResultBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        if (args == null) return;

        int score          = args.getInt("score", 0);
        int correctCount   = args.getInt("correctCount", 0);
        int totalQuestions = args.getInt("totalQuestions", 0);
        long timeSec       = args.getLong("timeTakenSeconds", 0);
        String resultsStr  = args.getString("resultsStr", "");
        String lessonId    = args.getString("lessonId",    "");
        String subjectId   = args.getString("subjectId",   "");
        String lessonTitle = args.getString("lessonTitle", "");
        String subjectName = args.getString("subjectName", "");
        String lessonNumericId = args.getString("lessonNumericId", "");
        String questionsJson = args.getString("questionsJson", "");
        String answersJson   = args.getString("selectedAnswersJson", "");
        reviewMode           = args.getBoolean("reviewMode", false);

        snapshot        = QuestionSnapshotUtil.jsonToQuestions(questionsJson);
        selectedAnswers = QuestionSnapshotUtil.jsonToAnswers(answersJson);

        // Nếu mở từ history mà chưa có resultsStr → suy ra từ snapshot
        if ((resultsStr == null || resultsStr.isEmpty()) && !snapshot.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < snapshot.size(); i++) {
                String sel = i < selectedAnswers.length ? selectedAnswers[i] : null;
                boolean ok = snapshot.get(i).isCorrect(sel);
                sb.append(ok ? "1" : "0");
                if (i < snapshot.size() - 1) sb.append(",");
            }
            resultsStr = sb.toString();
        }

        bindResults(score, correctCount, totalQuestions, timeSec, resultsStr);
        renderAnswerDetail();
        setupButtons(lessonId, subjectId, lessonTitle, subjectName, lessonNumericId);
    }

    private void bindResults(int score, int correct, int total, long timeSec, String resultsStr) {
        int incorrect = total - correct;

        String emoji, title;
        if (score >= 80) { emoji = "🎉"; title = "Excellent!"; }
        else if (score >= 60) { emoji = "👍"; title = "Well Done!"; }
        else if (score >= 40) { emoji = "💪"; title = "Keep Going!"; }
        else { emoji = "📚"; title = "Try Again!"; }

        binding.tvResultEmoji.setText(emoji);
        binding.tvResultTitle.setText(reviewMode ? "Reviewing Attempt" : title);
        binding.tvScore.setText(score + "/100");

        binding.tvCorrectCount.setText(String.valueOf(correct));
        binding.tvIncorrectCount.setText(String.valueOf(incorrect));

        long mins = timeSec / 60;
        long secs = timeSec % 60;
        binding.tvTimeTaken.setText(String.format(Locale.getDefault(), "%d:%02d", mins, secs));

        buildReviewList(resultsStr);
    }

    /** Top mini-list: 1 row per question with green/red icon. */
    private void buildReviewList(String resultsStr) {
        binding.llReviewList.removeAllViews();
        if (resultsStr == null || resultsStr.isEmpty()) return;

        String[] results = resultsStr.split(",");
        float density = getResources().getDisplayMetrics().density;
        int itemMargin = (int)(8 * density);

        for (int i = 0; i < results.length; i++) {
            boolean correct = "1".equals(results[i]);

            LinearLayout row = new LinearLayout(requireContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 0, i < results.length - 1 ? itemMargin : 0);
            row.setLayoutParams(params);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int padding = (int)(12 * density);
            row.setPadding(padding, padding, padding, padding);

            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.RECTANGLE);
            bg.setCornerRadius(8 * density);
            bg.setColor(correct ? 0xFFE8F5E9 : 0xFFFFEBEE);
            row.setBackground(bg);

            TextView label = new TextView(requireContext());
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            label.setLayoutParams(labelParams);
            label.setText("Question " + (i + 1));
            label.setTextColor(Color.parseColor("#2D3436"));
            label.setTextSize(14f);

            ImageView icon = new ImageView(requireContext());
            int iconSize = (int)(28 * density);
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(iconSize, iconSize);
            icon.setLayoutParams(iconParams);
            icon.setImageResource(correct ? R.drawable.ic_check_circle : R.drawable.ic_wrong_circle);

            // Click to scroll-jump to detailed view in card_answer_detail
            final int qIndex = i;
            row.setOnClickListener(v -> scrollToDetail(qIndex));

            row.addView(label);
            row.addView(icon);
            binding.llReviewList.addView(row);
        }
    }

    private void scrollToDetail(int qIndex) {
        if (snapshot.isEmpty()) return;
        if (!showAllInDetail) {
            // Người dùng click vào câu đúng nhưng đang ẩn → bật show all
            String sel = qIndex < selectedAnswers.length ? selectedAnswers[qIndex] : null;
            if (qIndex < snapshot.size() && snapshot.get(qIndex).isCorrect(sel)) {
                showAllInDetail = true;
                binding.btnToggleFilter.setText("Show wrong only");
                renderAnswerDetail();
            }
        }
        binding.cardAnswerDetail.post(() -> {
            int[] loc = new int[2];
            binding.cardAnswerDetail.getLocationOnScreen(loc);
            View root = binding.getRoot();
            if (root instanceof androidx.core.widget.NestedScrollView) {
                ((androidx.core.widget.NestedScrollView) root)
                        .smoothScrollTo(0, binding.cardAnswerDetail.getTop());
            }
        });
    }

    /** Bottom card: detailed per-question explanation, with options highlighted. */
    private void renderAnswerDetail() {
        binding.llAnswerDetail.removeAllViews();
        if (snapshot.isEmpty()) {
            if (reviewMode) {
                // Bài cũ trước khi có snapshot → cho biết là không thể xem chi tiết
                binding.cardAnswerDetail.setVisibility(View.VISIBLE);
                binding.btnToggleFilter.setVisibility(View.GONE);
                TextView empty = new TextView(requireContext());
                empty.setText("Bài làm này được lưu trước khi tính năng review chi tiết "
                        + "được bật. Hãy làm bài mới để xem từng câu đúng/sai và giải thích.");
                empty.setTextColor(Color.parseColor("#6D4C41"));
                empty.setTextSize(13f);
                empty.setLineSpacing(0, 1.3f);
                int p = (int) (12 * getResources().getDisplayMetrics().density);
                empty.setPadding(p, p, p, p);
                binding.llAnswerDetail.addView(empty);
            } else {
                binding.cardAnswerDetail.setVisibility(View.GONE);
            }
            return;
        }
        binding.btnToggleFilter.setVisibility(View.VISIBLE);
        binding.cardAnswerDetail.setVisibility(View.VISIBLE);

        int wrongCount = 0;
        for (int i = 0; i < snapshot.size(); i++) {
            String sel = i < selectedAnswers.length ? selectedAnswers[i] : null;
            if (!snapshot.get(i).isCorrect(sel)) wrongCount++;
        }

        // Auto-decide: nếu không có câu sai → mặc định show all (toàn bộ đúng)
        if (wrongCount == 0) showAllInDetail = true;

        binding.btnToggleFilter.setText(showAllInDetail ? "Show wrong only" : "Show all");
        binding.btnToggleFilter.setOnClickListener(v -> {
            showAllInDetail = !showAllInDetail;
            renderAnswerDetail();
        });

        float density = getResources().getDisplayMetrics().density;
        int gap = (int) (12 * density);

        boolean rendered = false;
        for (int i = 0; i < snapshot.size(); i++) {
            QuizQuestion q = snapshot.get(i);
            String sel = i < selectedAnswers.length ? selectedAnswers[i] : null;
            boolean correct = q.isCorrect(sel);

            if (!showAllInDetail && correct) continue;

            View card = buildDetailCard(i, q, sel, correct, density);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (rendered) lp.topMargin = gap;
            binding.llAnswerDetail.addView(card, lp);
            rendered = true;
        }

        if (!rendered) {
            TextView empty = new TextView(requireContext());
            empty.setText("🎉  All answers are correct!");
            empty.setTextColor(Color.parseColor("#2E7D32"));
            empty.setTextSize(14f);
            empty.setPadding(0, (int)(12 * density), 0, (int)(12 * density));
            binding.llAnswerDetail.addView(empty);
        }
    }

    private View buildDetailCard(int idx, QuizQuestion q, String selected,
                                 boolean correct, float density) {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (12 * density);
        box.setPadding(pad, pad, pad, pad);

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(10 * density);
        bg.setColor(correct ? COLOR_GREEN_BG : COLOR_RED_BG);
        bg.setStroke((int)(1 * density), correct ? COLOR_GREEN_BORDER : COLOR_RED_BORDER);
        box.setBackground(bg);

        // Header: "Question N" + status
        LinearLayout header = new LinearLayout(requireContext());
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(requireContext());
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        title.setLayoutParams(titleLp);
        title.setText("Question " + (idx + 1));
        title.setTypeface(null, Typeface.BOLD);
        title.setTextSize(14f);
        title.setTextColor(Color.parseColor("#2D3436"));
        header.addView(title);

        TextView status = new TextView(requireContext());
        status.setText(correct ? "✓ Correct" : "✗ Wrong");
        status.setTypeface(null, Typeface.BOLD);
        status.setTextSize(12f);
        status.setTextColor(correct ? 0xFF2E7D32 : 0xFFC62828);
        header.addView(status);

        box.addView(header);

        // Passage / audio note (only if present)
        if (q.getPassageText() != null && !q.getPassageText().trim().isEmpty()) {
            TextView passage = new TextView(requireContext());
            passage.setText("📖  " + q.getPassageText());
            passage.setTextColor(Color.parseColor("#5D4037"));
            passage.setTextSize(12f);
            passage.setLineSpacing(0, 1.3f);
            LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pLp.topMargin = (int)(8 * density);
            box.addView(passage, pLp);
        }

        // Question text
        TextView qText = new TextView(requireContext());
        qText.setText(q.getQuestionText());
        qText.setTextColor(Color.parseColor("#2D3436"));
        qText.setTextSize(14f);
        qText.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams qLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qLp.topMargin = (int)(8 * density);
        box.addView(qText, qLp);

        boolean isWriting = "writing_prompt".equalsIgnoreCase(q.getQuestionType());
        if (isWriting) {
            // Word limit / rubric / your answer / sample
            if (q.getWordLimit() != null && !q.getWordLimit().isEmpty()) {
                TextView wl = new TextView(requireContext());
                wl.setText("Word limit: " + q.getWordLimit());
                wl.setTextColor(0xFF6A1B9A);
                wl.setTextSize(12f);
                LinearLayout.LayoutParams wlLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                wlLp.topMargin = (int)(6 * density);
                box.addView(wl, wlLp);
            }
            if (q.getRubric() != null && !q.getRubric().isEmpty()) {
                TextView rb = new TextView(requireContext());
                rb.setText("Tiêu chí: " + q.getRubric());
                rb.setTextColor(Color.parseColor("#37474F"));
                rb.setTextSize(12f);
                LinearLayout.LayoutParams rbLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rbLp.topMargin = (int)(4 * density);
                box.addView(rb, rbLp);
            }

            // User's typed answer
            TextView yourLabel = new TextView(requireContext());
            yourLabel.setText("Bài viết của bạn:");
            yourLabel.setTypeface(null, Typeface.BOLD);
            yourLabel.setTextSize(13f);
            yourLabel.setTextColor(Color.parseColor("#37474F"));
            LinearLayout.LayoutParams ylp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ylp.topMargin = (int)(10 * density);
            box.addView(yourLabel, ylp);

            TextView userTv = new TextView(requireContext());
            String yourText = (selected == null || selected.isEmpty())
                    ? "(Bạn chưa nhập câu trả lời.)" : selected;
            userTv.setText(yourText);
            userTv.setTextColor(Color.parseColor("#263238"));
            userTv.setTextSize(13f);
            userTv.setLineSpacing(0, 1.4f);
            int up = (int)(10 * density);
            userTv.setPadding(up, up, up, up);
            GradientDrawable ubg = new GradientDrawable();
            ubg.setShape(GradientDrawable.RECTANGLE);
            ubg.setCornerRadius(6 * density);
            ubg.setColor(0xFFFFFFFF);
            ubg.setStroke((int)(1 * density), COLOR_GRAY_BORDER);
            userTv.setBackground(ubg);
            LinearLayout.LayoutParams utvLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            utvLp.topMargin = (int)(4 * density);
            box.addView(userTv, utvLp);

            // Sample answer
            if (q.getSampleAnswer() != null && !q.getSampleAnswer().isEmpty()) {
                TextView sLabel = new TextView(requireContext());
                sLabel.setText("Đáp án mẫu:");
                sLabel.setTypeface(null, Typeface.BOLD);
                sLabel.setTextSize(13f);
                sLabel.setTextColor(0xFF2E7D32);
                LinearLayout.LayoutParams slLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                slLp.topMargin = (int)(10 * density);
                box.addView(sLabel, slLp);

                TextView sample = new TextView(requireContext());
                sample.setText(q.getSampleAnswer());
                sample.setTextColor(Color.parseColor("#1B5E20"));
                sample.setTextSize(13f);
                sample.setLineSpacing(0, 1.4f);
                int sp = (int)(10 * density);
                sample.setPadding(sp, sp, sp, sp);
                GradientDrawable sbg = new GradientDrawable();
                sbg.setShape(GradientDrawable.RECTANGLE);
                sbg.setCornerRadius(6 * density);
                sbg.setColor(COLOR_GREEN_BG);
                sbg.setStroke((int)(1 * density), COLOR_GREEN_BORDER);
                sample.setBackground(sbg);
                LinearLayout.LayoutParams slpa = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                slpa.topMargin = (int)(4 * density);
                box.addView(sample, slpa);
            }

            return box;
        }

        // 4 options highlighted
        if (q.getOptions() != null) {
            for (int j = 0; j < q.getOptions().size(); j++) {
                String key = (String) q.getOptions().get(j).get("key");
                String text = (String) q.getOptions().get(j).get("text");
                if (key == null) continue;

                boolean isCorrectOpt = key.equals(q.getCorrectAnswer());
                boolean isUserOpt    = key.equals(selected);

                int bgColor, borderColor;
                String marker;
                if (isCorrectOpt) {
                    bgColor = COLOR_GREEN_BG; borderColor = COLOR_GREEN_BORDER;
                    marker = "✓";
                } else if (isUserOpt) {
                    bgColor = COLOR_RED_BG; borderColor = COLOR_RED_BORDER;
                    marker = "✗";
                } else {
                    bgColor = 0xFFFFFFFF; borderColor = COLOR_GRAY_BORDER;
                    marker = "";
                }

                LinearLayout optRow = new LinearLayout(requireContext());
                optRow.setOrientation(LinearLayout.HORIZONTAL);
                optRow.setGravity(Gravity.CENTER_VERTICAL);
                int op = (int)(10 * density);
                optRow.setPadding(op, op, op, op);

                GradientDrawable obg = new GradientDrawable();
                obg.setShape(GradientDrawable.RECTANGLE);
                obg.setCornerRadius(8 * density);
                obg.setColor(bgColor);
                obg.setStroke((int)(1 * density), borderColor);
                optRow.setBackground(obg);

                TextView keyTv = new TextView(requireContext());
                keyTv.setText(key + ".");
                keyTv.setTypeface(null, Typeface.BOLD);
                keyTv.setTextSize(13f);
                keyTv.setTextColor(Color.parseColor("#37474F"));
                LinearLayout.LayoutParams kLp = new LinearLayout.LayoutParams(
                        (int)(22 * density), ViewGroup.LayoutParams.WRAP_CONTENT);
                optRow.addView(keyTv, kLp);

                TextView textTv = new TextView(requireContext());
                textTv.setText(text == null ? "" : text);
                textTv.setTextColor(Color.parseColor("#37474F"));
                textTv.setTextSize(13f);
                LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                tLp.leftMargin = (int)(4 * density);
                optRow.addView(textTv, tLp);

                if (!marker.isEmpty()) {
                    TextView mTv = new TextView(requireContext());
                    mTv.setText(marker);
                    mTv.setTypeface(null, Typeface.BOLD);
                    mTv.setTextSize(14f);
                    mTv.setTextColor(isCorrectOpt ? 0xFF2E7D32 : 0xFFC62828);
                    optRow.addView(mTv);
                }

                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rowLp.topMargin = (int)(6 * density);
                box.addView(optRow, rowLp);
            }
        }

        // "Your answer" + "Correct answer" summary
        if (!correct) {
            String userText = selected == null
                    ? "(not answered)"
                    : selected + ". " + q.getOptionText(selected);
            String correctText = q.getCorrectAnswer() == null ? "" :
                    q.getCorrectAnswer() + ". " + q.getOptionText(q.getCorrectAnswer());

            TextView yours = makeLabelLine("Your answer:  ", userText, 0xFFC62828);
            yours.setLineSpacing(0, 1.3f);
            LinearLayout.LayoutParams ylp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ylp.topMargin = (int)(10 * density);
            box.addView(yours, ylp);

            TextView corr = makeLabelLine("Correct answer:  ", correctText, 0xFF2E7D32);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = (int)(4 * density);
            box.addView(corr, clp);
        }

        // Explanation
        if (q.getExplanation() != null && !q.getExplanation().trim().isEmpty()) {
            TextView exp = new TextView(requireContext());
            exp.setText("💡  " + q.getExplanation());
            exp.setTextColor(Color.parseColor("#37474F"));
            exp.setTextSize(13f);
            exp.setLineSpacing(0, 1.3f);
            int ep = (int)(10 * density);
            exp.setPadding(ep, ep, ep, ep);

            GradientDrawable ebg = new GradientDrawable();
            ebg.setShape(GradientDrawable.RECTANGLE);
            ebg.setCornerRadius(6 * density);
            ebg.setColor(COLOR_GRAY_BG);
            exp.setBackground(ebg);

            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            elp.topMargin = (int)(10 * density);
            box.addView(exp, elp);
        }

        return box;
    }

    private TextView makeLabelLine(String label, String value, int valueColor) {
        TextView tv = new TextView(requireContext());
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
        sb.append(label);
        int start = sb.length();
        sb.append(value);
        sb.setSpan(new android.text.style.ForegroundColorSpan(valueColor),
                start, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),
                start, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tv.setText(sb);
        tv.setTextSize(13f);
        tv.setTextColor(Color.parseColor("#37474F"));
        return tv;
    }

    private void setupButtons(String lessonId, String subjectId,
                               String lessonTitle, String subjectName,
                               String lessonNumericId) {
        if (reviewMode) {
            binding.btnTryAgain.setVisibility(View.GONE);
            binding.btnBackToHome.setText("Back");
        }
        binding.btnBackToHome.setOnClickListener(v -> {
            androidx.navigation.NavController nav =
                    Navigation.findNavController(requireView());
            if (!nav.popBackStack()) {
                nav.popBackStack(R.id.homeFragment, false);
            }
        });

        binding.btnTryAgain.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString("lessonId",        lessonId);
            args.putString("subjectId",       subjectId);
            args.putString("lessonTitle",     lessonTitle);
            args.putString("subjectName",     subjectName);
            args.putString("lessonNumericId", lessonNumericId);
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_quizResult_to_quiz, args);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
