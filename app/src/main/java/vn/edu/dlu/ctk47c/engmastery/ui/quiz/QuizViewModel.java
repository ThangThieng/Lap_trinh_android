package vn.edu.dlu.ctk47c.engmastery.ui.quiz;

import android.os.CountDownTimer;
import android.util.Log;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import vn.edu.dlu.ctk47c.engmastery.data.model.QuizQuestion;
import vn.edu.dlu.ctk47c.engmastery.data.repository.QuizRepository;
import vn.edu.dlu.ctk47c.engmastery.util.QuestionSnapshotUtil;

public class QuizViewModel extends ViewModel {

    private static final String TAG = "QuizViewModel";

    private final MutableLiveData<List<QuizQuestion>> questions   = new MutableLiveData<>();
    private final MutableLiveData<String>             timerText   = new MutableLiveData<>("10:00");
    private final MutableLiveData<Boolean>            timerWarning= new MutableLiveData<>(false);
    private final MutableLiveData<QuizResult>         quizResult  = new MutableLiveData<>();
    private final MutableLiveData<String>             loadError   = new MutableLiveData<>();
    private final QuizRepository repository = QuizRepository.getInstance();

    // selectedAnswers[i] = "A"|"B"|"C"|"D", hoặc null nếu chưa chọn
    private String[] selectedAnswers;
    private CountDownTimer countDownTimer;
    private long remainingMillis = 10 * 60 * 1000L;
    private long startTimeMillis;
    private boolean submitted = false;

    // Lưu để timer auto-submit không mất dữ liệu
    private String lessonId    = "";
    private String lessonTitle = "";
    private String subjectId   = "";   // "grammar" | "vocabulary" | ...
    private String subjectName = "";
    private String lessonNumericId = ""; // "1" | "2" | "3" | "Test" — dùng để query Firestore

    public LiveData<List<QuizQuestion>> getQuestions()    { return questions; }
    public LiveData<String>             getTimerText()    { return timerText; }
    public LiveData<Boolean>            getTimerWarning() { return timerWarning; }
    public LiveData<QuizResult>         getQuizResult()   { return quizResult; }
    public LiveData<String>             getLoadError()    { return loadError; }

    public String[] getSelectedAnswers()                  { return selectedAnswers; }
    public boolean  isSubmitted()                         { return submitted; }

    /**
     * @param lessonId        Firestore document ID của lesson (dùng cho markComplete)
     * @param lessonTitle     Tiêu đề lesson
     * @param subjectId       "grammar" | "vocabulary" | ... (= skill trong Firestore questions)
     * @param subjectName     Tên hiển thị
     * @param lessonNumericId "1" | "2" | "3" | "Test" — field lessonId trong questions collection
     */
    public void init(String lessonId, String lessonTitle,
                     String subjectId, String subjectName,
                     String lessonNumericId) {
        this.lessonId         = lessonId;
        this.lessonTitle      = lessonTitle;
        this.subjectId        = subjectId;
        this.subjectName      = subjectName;
        this.lessonNumericId  = lessonNumericId;
    }

    public void loadQuestions(String skill, String lessonNumericId) {
        Log.d(TAG, "loadQuestions skill=" + skill + " lessonId=" + lessonNumericId);

        repository.getQuestions(skill, lessonNumericId)
                .addOnSuccessListener(list -> {
                    if (list == null || list.isEmpty()) {
                        Log.w(TAG, "Firestore trả về 0 câu hỏi cho skill=" + skill
                                + " lessonId=" + lessonNumericId);
                        loadError.postValue("Chưa có câu hỏi cho bài này. "
                                + "Vui lòng kiểm tra dữ liệu đã seed lên Firestore.");
                        questions.postValue(new ArrayList<>());
                        return;
                    }
                    selectedAnswers = new String[list.size()]; // null = chưa chọn
                    startTimeMillis = System.currentTimeMillis();
                    questions.postValue(list);
                    startTimer();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "loadQuestions FAILED skill=" + skill
                            + " lessonId=" + lessonNumericId, e);
                    String msg = e.getMessage() != null ? e.getMessage() : "Unknown error";
                    if (msg.toLowerCase(Locale.ROOT).contains("index")
                            || msg.toLowerCase(Locale.ROOT).contains("failed_precondition")) {
                        loadError.postValue("Firestore yêu cầu tạo Composite Index. "
                                + "Xem hướng dẫn trong seed/FIREBASE_INDEX.md.");
                    } else {
                        loadError.postValue("Không thể tải câu hỏi: " + msg);
                    }
                    questions.postValue(new ArrayList<>());
                });
    }

    /** Ghi nhận đáp án người dùng chọn. optionKey = "A" | "B" | "C" | "D" */
    public void selectAnswer(int questionIndex, String optionKey) {
        if (!submitted && selectedAnswers != null
                && questionIndex >= 0 && questionIndex < selectedAnswers.length) {
            selectedAnswers[questionIndex] = optionKey;
        }
    }

    private void startTimer() {
        if (countDownTimer != null) countDownTimer.cancel();
        countDownTimer = new CountDownTimer(remainingMillis, 1000) {
            @Override
            public void onTick(long millis) {
                remainingMillis = millis;
                long m = millis / 60000, s = (millis % 60000) / 1000;
                timerText.postValue(String.format(Locale.getDefault(), "%02d:%02d", m, s));
                timerWarning.postValue(millis < 60000);
            }
            @Override
            public void onFinish() {
                timerText.postValue("00:00");
                submitQuiz();
            }
        }.start();
    }

    public void submitQuiz() { submitQuiz(null); }

    /**
     * @param writingAnswers map index → đoạn văn user gõ (chỉ writing prompt mới có)
     *                       null khi không có. Writing prompt được tính ĐÚNG khi user
     *                       gõ ít nhất 10 ký tự (đã thực sự làm bài) — vì không có
     *                       đáp án "đúng" duy nhất cho bài viết tự luận.
     */
    public void submitQuiz(Map<Integer, String> writingAnswers) {
        if (submitted) return;
        submitted = true;
        if (countDownTimer != null) countDownTimer.cancel();

        List<QuizQuestion> questionList = questions.getValue();
        if (questionList == null) return;

        int total = questionList.size();
        int correct = 0;
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < total; i++) {
            QuizQuestion q = questionList.get(i);
            boolean ok;
            if ("writing_prompt".equalsIgnoreCase(q.getQuestionType())) {
                String txt = writingAnswers != null
                        ? (writingAnswers.getOrDefault(i, "") == null ? "" : writingAnswers.get(i))
                        : "";
                ok = txt != null && txt.trim().length() >= 10;
                // Lưu nội dung user gõ vào selectedAnswers để QuizResultFragment hiển thị lại
                if (selectedAnswers != null && i < selectedAnswers.length) {
                    selectedAnswers[i] = txt != null ? txt : "";
                }
            } else {
                String selected = (selectedAnswers != null) ? selectedAnswers[i] : null;
                ok = q.isCorrect(selected);
            }
            if (ok) correct++;
            sb.append(ok ? "1" : "0");
            if (i < total - 1) sb.append(",");
        }

        int score  = total > 0 ? (int) Math.round((double) correct / total * 100) : 0;
        long timeSec = (System.currentTimeMillis() - startTimeMillis) / 1000;

        Log.d(TAG, "submitQuiz score=" + score + " correct=" + correct + "/" + total);

        saveHistory(correct, total, score, timeSec);
        quizResult.postValue(new QuizResult(score, correct, total, timeSec, sb.toString()));
    }

    private void saveHistory(int correct, int total, int score, long timeSec) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String questionsJson = QuestionSnapshotUtil.questionsToJson(questions.getValue());
        String answersJson   = QuestionSnapshotUtil.answersToJson(selectedAnswers);
        repository.saveHistory(user.getUid(), lessonId, lessonTitle,
                subjectId, subjectName, correct, total, score, timeSec,
                questionsJson, answersJson);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (countDownTimer != null) countDownTimer.cancel();
    }

    // ─── Result class ────────────────────────────────────────────────────────

    public static class QuizResult {
        public final int    score;
        public final int    correctCount;
        public final int    totalQuestions;
        public final long   timeTakenSeconds;
        public final String resultsStr;

        QuizResult(int score, int correctCount, int totalQuestions,
                   long timeTakenSeconds, String resultsStr) {
            this.score           = score;
            this.correctCount    = correctCount;
            this.totalQuestions  = totalQuestions;
            this.timeTakenSeconds= timeTakenSeconds;
            this.resultsStr      = resultsStr;
        }
    }
}
