package vn.edu.dlu.ctk47c.engmastery.ui.home;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import vn.edu.dlu.ctk47c.engmastery.data.local.SubjectDataSource;
import vn.edu.dlu.ctk47c.engmastery.data.model.Subject;
import vn.edu.dlu.ctk47c.engmastery.data.remote.FirestoreManager;

public class HomeViewModel extends ViewModel {

    private static final String TAG = "HomeViewModel";

    private final MutableLiveData<String> greeting = new MutableLiveData<>();
    private final MutableLiveData<Integer> lessonsCompleted = new MutableLiveData<>(0);
    private final MutableLiveData<List<Subject>> subjects = new MutableLiveData<>();
    private final FirestoreManager firestoreManager = FirestoreManager.getInstance();

    // Real-time listener — tự cập nhật khi user data thay đổi trên Firestore
    private ListenerRegistration userListener;

    // Total lessons per subject (load 1 lần từ Firestore)
    private final Map<String, Integer> totalLessonsPerSubject = new HashMap<>();
    // Latest completed lessons (lưu lại để recompute progress khi totals load xong)
    private List<String> latestCompletedLessons = new ArrayList<>();

    public LiveData<String> getGreeting() { return greeting; }
    public LiveData<Integer> getLessonsCompleted() { return lessonsCompleted; }
    public LiveData<List<Subject>> getSubjects() { return subjects; }

    public void loadData() {
        subjects.setValue(SubjectDataSource.getSubjects());
        loadGreeting();
        loadTotalLessonsPerSubject();
        listenUserProgress();
    }

    /** Đếm tổng số lesson trong mỗi subject để tính phần trăm tiến độ. */
    private void loadTotalLessonsPerSubject() {
        firestoreManager.lessonsCollection().get()
                .addOnSuccessListener(snap -> {
                    totalLessonsPerSubject.clear();
                    for (QueryDocumentSnapshot doc : snap) {
                        String subjectId = doc.getString("subjectId");
                        if (subjectId == null) continue;
                        totalLessonsPerSubject.merge(subjectId, 1, Integer::sum);
                    }
                    Log.d(TAG, "Total lessons per subject: " + totalLessonsPerSubject);
                    // Sau khi có totals, tính lại progress với completed cuối cùng (nếu có)
                    recomputeProgress();
                })
                .addOnFailureListener(e -> Log.e(TAG, "Load total lessons failed", e));
    }

    private void loadGreeting() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String name = user.getDisplayName();
        if (name != null && !name.isEmpty()) {
            greeting.setValue("Hi, " + name + "!");
        } else {
            firestoreManager.userDocument(user.getUid()).get()
                    .addOnSuccessListener(doc -> {
                        String n = doc.exists() ? doc.getString("name") : null;
                        greeting.postValue("Hi, " + (n != null ? n : "Học viên") + "!");
                    });
        }
    }

    /**
     * Real-time listener: tự động cập nhật progress khi user hoàn thành lesson/quiz
     * mà không cần pull-to-refresh.
     *
     * Progress tính theo:  (số lesson đã hoàn thành / tổng số lesson) * 100
     * — đếm từ array `completedLessons` (chứa các lessonId dạng "grammar_1"),
     * KHÔNG dùng field `subjectProgress` cũ vì nó là counter thô và đếm trùng.
     */
    private void listenUserProgress() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        if (userListener != null) userListener.remove();

        userListener = firestoreManager.userDocument(user.getUid())
                .addSnapshotListener((document, e) -> {
                    if (e != null || document == null || !document.exists()) return;

                    @SuppressWarnings("unchecked")
                    List<String> completedList =
                            (List<String>) document.get("completedLessons");
                    if (completedList == null) completedList = new ArrayList<>();
                    latestCompletedLessons = completedList;

                    // lessonsCompleted: ưu tiên field (nếu Firestore có), fallback về size.
                    Long completed = document.getLong("lessonsCompleted");
                    int countDisplay = completed != null
                            ? completed.intValue() : completedList.size();
                    lessonsCompleted.postValue(countDisplay);

                    recomputeProgress();
                });
    }

    /**
     * Đếm số lesson đã hoàn thành theo từng subject và quy về phần trăm.
     * Document id của lesson theo seed.js: "{subjectId}_{lessonId}" (vd. "grammar_1").
     */
    private void recomputeProgress() {
        List<Subject> current = subjects.getValue();
        if (current == null) return;
        if (totalLessonsPerSubject.isEmpty()) return;

        // Đếm theo subject từ completedLessons; dùng Set để chống trùng lặp
        Map<String, Set<String>> doneBySubject = new HashMap<>();
        for (String lessonDocId : latestCompletedLessons) {
            if (lessonDocId == null) continue;
            int underscore = lessonDocId.indexOf('_');
            if (underscore <= 0) continue;
            String subjectId = lessonDocId.substring(0, underscore);
            doneBySubject
                    .computeIfAbsent(subjectId, k -> new HashSet<>())
                    .add(lessonDocId);
        }

        List<Subject> updated = new ArrayList<>(current);
        for (Subject s : updated) {
            int total = totalLessonsPerSubject.getOrDefault(s.getId(), 0);
            int done = doneBySubject.containsKey(s.getId())
                    ? doneBySubject.get(s.getId()).size() : 0;
            int pct = (total > 0) ? Math.min(100, (int) Math.round(done * 100.0 / total)) : 0;
            s.setProgress(pct);
        }
        subjects.postValue(updated);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (userListener != null) {
            userListener.remove();
            userListener = null;
        }
    }
}
