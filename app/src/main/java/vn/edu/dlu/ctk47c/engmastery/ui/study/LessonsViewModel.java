package vn.edu.dlu.ctk47c.engmastery.ui.study;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import vn.edu.dlu.ctk47c.engmastery.data.model.Lesson;
import vn.edu.dlu.ctk47c.engmastery.data.repository.LessonRepository;

public class LessonsViewModel extends ViewModel {

    private final MutableLiveData<List<Lesson>> lessons = new MutableLiveData<>();
    private final MutableLiveData<Set<String>> completedLessons = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final LessonRepository repository = LessonRepository.getInstance();

    public LiveData<List<Lesson>> getLessons() { return lessons; }
    public LiveData<Set<String>> getCompletedLessons() { return completedLessons; }
    public LiveData<Boolean> getIsLoading() { return isLoading; }

    public void loadLessons(String subjectId) {
        isLoading.setValue(true);
        repository.getLessonsBySubjectId(subjectId)
                .addOnSuccessListener(lessonList -> {
                    isLoading.postValue(false);
                    lessons.postValue(lessonList);
                    if (!lessonList.isEmpty()) loadCompletedLessons();
                })
                .addOnFailureListener(e -> {
                    isLoading.postValue(false);
                    lessons.postValue(new ArrayList<>());
                });
    }

    private void loadCompletedLessons() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        repository.getCompletedLessons(user.getUid())
                .addOnSuccessListener(completed -> completedLessons.postValue(completed));
    }
}
