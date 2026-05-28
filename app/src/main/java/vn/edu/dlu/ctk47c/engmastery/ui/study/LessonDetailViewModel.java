package vn.edu.dlu.ctk47c.engmastery.ui.study;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import vn.edu.dlu.ctk47c.engmastery.data.model.Lesson;
import vn.edu.dlu.ctk47c.engmastery.data.repository.LessonRepository;
import vn.edu.dlu.ctk47c.engmastery.data.repository.UserRepository;

public class LessonDetailViewModel extends ViewModel {

    private static final String TAG = "LessonDetailViewModel";

    private final MutableLiveData<Lesson> lesson = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final LessonRepository repository = LessonRepository.getInstance();

    public LiveData<Lesson> getLesson() { return lesson; }
    public LiveData<Boolean> getIsLoading() { return isLoading; }

    public void loadLesson(String lessonId) {
        isLoading.setValue(true);
        repository.getLessonById(lessonId)
                .addOnSuccessListener(data -> {
                    isLoading.postValue(false);
                    lesson.postValue(data);
                })
                .addOnFailureListener(e -> {
                    isLoading.postValue(false);
                    Log.e(TAG, "Lỗi tải bài học", e);
                });
    }

    /**
     * Đánh dấu lesson hoàn thành + cập nhật subjectProgress cho subject tương ứng.
     */
    public void markLessonCompleted(String lessonId) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        Lesson currentLesson = lesson.getValue();
        String subjectId = currentLesson != null ? currentLesson.getSubjectId() : null;

        repository.markLessonCompleted(user.getUid(), lessonId)
                .addOnSuccessListener(unused -> {
                    Log.d(TAG, "Đã đánh dấu hoàn thành: " + lessonId);
                    // Cập nhật subjectProgress
                    if (subjectId != null) {
                        UserRepository.getInstance()
                                .incrementSubjectProgress(user.getUid(), subjectId);
                    }
                })
                .addOnFailureListener(e ->
                        Log.e(TAG, "Failed to mark lesson completed: " + lessonId, e));
    }
}
