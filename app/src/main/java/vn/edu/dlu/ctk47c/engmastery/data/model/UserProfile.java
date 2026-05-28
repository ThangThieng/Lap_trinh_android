package vn.edu.dlu.ctk47c.engmastery.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
// Định nghĩa cấu trúc dữ liệu người dùng trong Firestore
public class UserProfile {
    private String uid;
    private String name;
    private String email;
    private String avatarUrl;
    private String dateOfBirth;
    private String gender;
    private int totalQuizzes;
    private int bestScore;
    private int lessonsCompleted;
    private List<String> completedLessons;
    private Map<String, Integer> subjectProgress;

    @ServerTimestamp
    private Timestamp createdAt;

    public UserProfile() {
        // Required for Firestore
    }

    public UserProfile(String uid, String name, String email) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.totalQuizzes = 0;
        this.bestScore = 0;
        this.lessonsCompleted = 0;
        this.completedLessons = new ArrayList<>();
        this.subjectProgress = new HashMap<>();
    }

    // Getters and Setters
    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(String dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public int getTotalQuizzes() { return totalQuizzes; }
    public void setTotalQuizzes(int totalQuizzes) { this.totalQuizzes = totalQuizzes; }

    public int getBestScore() { return bestScore; }
    public void setBestScore(int bestScore) { this.bestScore = bestScore; }

    public int getLessonsCompleted() { return lessonsCompleted; }
    public void setLessonsCompleted(int lessonsCompleted) { this.lessonsCompleted = lessonsCompleted; }

    public List<String> getCompletedLessons() { return completedLessons; }
    public void setCompletedLessons(List<String> completedLessons) { this.completedLessons = completedLessons; }

    public Map<String, Integer> getSubjectProgress() { return subjectProgress; }
    public void setSubjectProgress(Map<String, Integer> subjectProgress) { this.subjectProgress = subjectProgress; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}