package vn.edu.dlu.ctk47c.engmastery.ui.profile;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.ListenerRegistration;

import vn.edu.dlu.ctk47c.engmastery.data.remote.FirestoreManager;
import vn.edu.dlu.ctk47c.engmastery.data.repository.UserRepository;

public class ProfileViewModel extends ViewModel {

    public static class ProfileStats {
        public final int totalQuizzes;
        public final int bestScore;
        public final String rank;
        public final int rankColor;

        ProfileStats(int totalQuizzes, int bestScore, String rank, int rankColor) {
            this.totalQuizzes = totalQuizzes;
            this.bestScore = bestScore;
            this.rank = rank;
            this.rankColor = rankColor;
        }
    }

    private final MutableLiveData<ProfileStats> stats = new MutableLiveData<>();
    private final MutableLiveData<String> displayName = new MutableLiveData<>();
    private final FirestoreManager firestoreManager = FirestoreManager.getInstance();
    private final UserRepository userRepository = UserRepository.getInstance();

    // Real-time listener cho profile stats
    private ListenerRegistration profileListener;

    public LiveData<ProfileStats> getStats() { return stats; }
    public LiveData<String> getDisplayName() { return displayName; }

    /**
     * Dùng real-time listener thay vì one-time get().
     * Stats tự cập nhật ngay khi user vừa hoàn thành quiz.
     */
    public void loadProfile() {
        FirebaseUser user = userRepository.getCurrentUser();
        if (user == null) return;

        String name = user.getDisplayName();
        displayName.setValue(name != null ? name : "Học viên");

        if (profileListener != null) profileListener.remove();

        profileListener = firestoreManager.userDocument(user.getUid())
                .addSnapshotListener((document, e) -> {
                    if (e != null || document == null || !document.exists()) return;

                    // Cập nhật name từ Firestore nếu Auth displayName rỗng
                    String firestoreName = document.getString("name");
                    if (firestoreName != null && !firestoreName.isEmpty()) {
                        displayName.postValue(firestoreName);
                    }

                    Long totalQuizzes = document.getLong("totalQuizzes");
                    Long bestScore = document.getLong("bestScore");
                    int quizzes = totalQuizzes != null ? totalQuizzes.intValue() : 0;
                    int score = bestScore != null ? bestScore.intValue() : 0;
                    String rank = computeRank(quizzes, score);
                    int color = getRankColor(rank);
                    stats.postValue(new ProfileStats(quizzes, score, rank, color));
                });
    }

    public void updateDisplayName(String newName) {
        FirebaseUser user = userRepository.getCurrentUser();
        if (user == null) return;
        UserProfileChangeRequest request = new UserProfileChangeRequest.Builder()
                .setDisplayName(newName)
                .build();
        user.updateProfile(request).addOnSuccessListener(unused -> {
            displayName.postValue(newName);
            firestoreManager.userDocument(user.getUid()).update("name", newName);
        });
    }

    private String computeRank(int quizzes, int bestScore) {
        if (quizzes >= 30 || bestScore >= 90) return "Gold";
        if (quizzes >= 10 || bestScore >= 60) return "Silver";
        if (quizzes >= 1)                     return "Bronze";
        return "—";
    }

    private int getRankColor(String rank) {
        switch (rank) {
            case "Gold":   return android.graphics.Color.parseColor("#FFC107");
            case "Silver": return android.graphics.Color.parseColor("#9E9E9E");
            case "Bronze": return android.graphics.Color.parseColor("#FF7043");
            default:       return android.graphics.Color.parseColor("#B2BEC3");
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (profileListener != null) {
            profileListener.remove();
            profileListener = null;
        }
    }
}
