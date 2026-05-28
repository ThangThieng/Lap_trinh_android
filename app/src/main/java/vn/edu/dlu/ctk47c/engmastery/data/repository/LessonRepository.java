package vn.edu.dlu.ctk47c.engmastery.data.repository;

import android.util.Log;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import vn.edu.dlu.ctk47c.engmastery.data.model.Lesson;
import vn.edu.dlu.ctk47c.engmastery.data.remote.FirestoreManager;
// Lấy đánh dấu hoàn thành bài học
public class LessonRepository {

    private static final String TAG = "LessonRepository";
    private static LessonRepository instance;
    private final FirestoreManager firestoreManager;

    private LessonRepository() {
        firestoreManager = FirestoreManager.getInstance();
    }

    public static synchronized LessonRepository getInstance() {
        if (instance == null) instance = new LessonRepository();
        return instance;
    }

    /**
     * Lấy lessons theo subjectId.
     *
     * Firestore collection "lessons" cần có các documents với field:
     *   subjectId: "grammar" | "vocabulary" | "reading" | "writing" | "listening"
     *   lessonId:  "1" | "2" | "3" | "Test"
     *   title, description, content, order, imageUrl, examples, hasQuiz
     *
     * Composite Index cần thiết: subjectId ASC + order ASC
     * Nếu query fail → kiểm tra Logcat để lấy link tạo index.
     */
    public Task<List<Lesson>> getLessonsBySubjectId(String subjectId) {
        Log.d(TAG, "getLessonsBySubjectId() subjectId=" + subjectId);

        return firestoreManager.lessonsCollection()
                .whereEqualTo("subjectId", subjectId)
                .orderBy("order", Query.Direction.ASCENDING)
                .get()
                .continueWith(task -> {
                    List<Lesson> lessons = new ArrayList<>();

                    if (!task.isSuccessful() || task.getResult() == null) {
                        Log.e(TAG, "getLessonsBySubjectId FAILED subjectId=" + subjectId
                                + " → " + (task.getException() != null
                                ? task.getException().getMessage() : "unknown error"));
                        // Gợi ý debug: Nếu lỗi FAILED_PRECONDITION → cần tạo Composite Index
                        // Nếu lỗi PERMISSION_DENIED → cập nhật Security Rules
                        return lessons;
                    }

                    int count = task.getResult().size();
                    Log.d("FIREBASE_DEBUG", "lessons collection='lessons' subjectId='" + subjectId
                            + "' → size=" + count);

                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        Log.d("FIREBASE_DEBUG", "  RAW docId=" + doc.getId() + " data=" + doc.getData());
                        Lesson lesson = doc.toObject(Lesson.class);
                        lesson.setId(doc.getId());
                        Log.d("FIREBASE_DEBUG", "  MAPPED title=" + lesson.getTitle()
                                + " lessonId=" + lesson.getLessonId()
                                + " order=" + lesson.getOrder());
                        lessons.add(lesson);
                    }
                    return lessons;
                });
    }

    public Task<Lesson> getLessonById(String lessonId) {
        Log.d(TAG, "getLessonById() lessonId=" + lessonId);

        return firestoreManager.lessonDocument(lessonId).get()
                .continueWith(task -> {
                    if (!task.isSuccessful() || task.getResult() == null
                            || !task.getResult().exists()) {
                        Log.e(TAG, "getLessonById NOT FOUND lessonId=" + lessonId
                                + (task.getException() != null
                                ? " → " + task.getException().getMessage() : ""));
                        return null;
                    }
                    Lesson lesson = task.getResult().toObject(Lesson.class);
                    if (lesson != null) {
                        lesson.setId(task.getResult().getId());
                        Log.d(TAG, "getLessonById SUCCESS title=" + lesson.getTitle());
                    }
                    return lesson;
                });
    }

    /**
     * Đánh dấu lesson hoàn thành (atomic: arrayUnion + increment counter).
     * Kiểm tra trùng lặp trước khi increment để tránh đếm nhiều lần.
     */
    public Task<Void> markLessonCompleted(String userId, String lessonId) {
        Log.d(TAG, "markLessonCompleted uid=" + userId + " lessonId=" + lessonId);
        DocumentReference userDoc = firestoreManager.userDocument(userId);

        return userDoc.get().continueWithTask(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                return Tasks.forException(task.getException() != null
                        ? task.getException() : new Exception("Cannot read user doc"));
            }

            @SuppressWarnings("unchecked")
            List<String> existing = (List<String>) task.getResult().get("completedLessons");
            if (existing != null && existing.contains(lessonId)) {
                Log.d(TAG, "Lesson already completed, skip increment");
                return Tasks.forResult(null);
            }

            return firestoreManager.getDb().runTransaction(transaction -> {
                transaction.update(userDoc, "completedLessons", FieldValue.arrayUnion(lessonId));
                transaction.update(userDoc, "lessonsCompleted", FieldValue.increment(1));
                return null;
            });
        });
    }

    public Task<Set<String>> getCompletedLessons(String userId) {
        return firestoreManager.userDocument(userId).get()
                .continueWith(task -> {
                    Set<String> completed = new HashSet<>();
                    if (task.isSuccessful() && task.getResult() != null
                            && task.getResult().exists()) {
                        @SuppressWarnings("unchecked")
                        List<String> list = (List<String>) task.getResult().get("completedLessons");
                        if (list != null) completed.addAll(list);
                    }
                    return completed;
                });
    }
}
