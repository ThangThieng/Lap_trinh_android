package vn.edu.dlu.ctk47c.engmastery.data.repository;

import android.util.Log;

import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.edu.dlu.ctk47c.engmastery.data.model.QuizQuestion;
import vn.edu.dlu.ctk47c.engmastery.data.remote.FirestoreManager;
//	Quản lý câu hỏi quiz
public class QuizRepository {

    private static final String TAG = "QuizRepository";
    private static QuizRepository instance;
    private final FirestoreManager firestoreManager;

    private QuizRepository() {
        firestoreManager = FirestoreManager.getInstance();
    }

    public static synchronized QuizRepository getInstance() {
        if (instance == null) instance = new QuizRepository();
        return instance;
    }

    /**
     * Lấy câu hỏi theo skill + lessonId.
     *
     * @param skill    "grammar" | "vocabulary" | "reading" | "writing" | "listening"
     * @param lessonId "1" | "2" | "3" | "Test"  (field lessonId trong Firestore, KHÔNG phải Firestore doc ID)
     *
     * Lưu ý: ta CỐ TÌNH KHÔNG dùng orderBy ở phía server để tránh yêu cầu composite index
     * cho cặp (skill, lessonId, questionId). Việc sắp xếp được thực hiện ở client.
     * Nhờ vậy người dùng không cần tạo index thủ công trong Firebase Console.
     */
    public Task<List<QuizQuestion>> getQuestions(String skill, String lessonId) {
        Log.d(TAG, "getQuestions() skill=" + skill + " lessonId=" + lessonId);

        return firestoreManager.questionsCollection()
                .whereEqualTo("skill", skill)
                .whereEqualTo("lessonId", lessonId)
                .get()
                .continueWith(task -> {
                    List<QuizQuestion> questions = new ArrayList<>();

                    if (!task.isSuccessful() || task.getResult() == null) {
                        Log.e(TAG, "getQuestions FAILED skill=" + skill + " lessonId=" + lessonId,
                                task.getException());
                        return questions;
                    }

                    int count = task.getResult().size();
                    Log.d("FIREBASE_DEBUG", "questions collection='questions' skill='" + skill
                            + "' lessonId='" + lessonId + "' → size=" + count);

                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        QuizQuestion q = doc.toObject(QuizQuestion.class);
                        q.setId(doc.getId());
                        questions.add(q);
                    }

                    // Sắp xếp theo questionId ở client (vd. GRA001 < GRA002 < ... < GRAT001)
                    Collections.sort(questions, new Comparator<QuizQuestion>() {
                        @Override
                        public int compare(QuizQuestion a, QuizQuestion b) {
                            String ka = a.getQuestionId() == null ? "" : a.getQuestionId();
                            String kb = b.getQuestionId() == null ? "" : b.getQuestionId();
                            return ka.compareTo(kb);
                        }
                    });

                    for (QuizQuestion q : questions) {
                        Log.d("FIREBASE_DEBUG", "  q=" + q.getQuestionId()
                                + " text=" + q.getQuestionText());
                    }
                    return questions;
                });
    }

    /**
     * Lưu lịch sử quiz VÀ cập nhật user stats (totalQuizzes, bestScore).
     * Đồng thời lưu snapshot câu hỏi + đáp án người dùng để có thể tra cứu lại sau này.
     */
    public void saveHistory(String userId, String lessonId, String lessonTitle,
                            String subjectId, String subjectName,
                            int correctCount, int totalQuestions, int score, long timeTakenSeconds,
                            String questionsJson, String selectedAnswersJson) {
        Map<String, Object> history = new HashMap<>();
        history.put("lessonId",        lessonId);
        history.put("lessonTitle",     lessonTitle);
        history.put("subjectId",       subjectId);
        history.put("subjectName",     subjectName);
        history.put("correctCount",    correctCount);
        history.put("totalQuestions",  totalQuestions);
        history.put("score",           score);
        history.put("timeTakenSeconds",timeTakenSeconds);
        history.put("date",            Timestamp.now());
        history.put("questionsJson",   questionsJson != null ? questionsJson : "");
        history.put("selectedAnswersJson", selectedAnswersJson != null ? selectedAnswersJson : "");

        firestoreManager.userHistoryCollection(userId)
                .add(history)
                .addOnSuccessListener(ref -> Log.d(TAG, "History saved: " + ref.getId()))
                .addOnFailureListener(e  -> Log.e(TAG, "History save FAILED uid=" + userId, e));

        UserRepository.getInstance().updateQuizStats(userId, score)
                .addOnFailureListener(e -> Log.e(TAG, "Stats update FAILED uid=" + userId, e));
    }
}
