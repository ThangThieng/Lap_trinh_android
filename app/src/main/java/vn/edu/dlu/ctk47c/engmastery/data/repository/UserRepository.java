package vn.edu.dlu.ctk47c.engmastery.data.repository;

import android.net.Uri;
import android.util.Log;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

import vn.edu.dlu.ctk47c.engmastery.data.model.UserProfile;
import vn.edu.dlu.ctk47c.engmastery.data.remote.FirebaseAuthManager;
import vn.edu.dlu.ctk47c.engmastery.data.remote.FirestoreManager;
// CRUD người dùng trên Firestore
public class UserRepository {

    private static final String TAG = "UserRepository";
    private static UserRepository instance;
    private final FirebaseAuthManager authManager;
    private final FirestoreManager firestoreManager;

    private UserRepository() {
        this.authManager = FirebaseAuthManager.getInstance();
        this.firestoreManager = FirestoreManager.getInstance();
    }

    public static synchronized UserRepository getInstance() {
        if (instance == null) {
            instance = new UserRepository();
        }
        return instance;
    }
// trả về user hiện tại xem có đăng nhập hay không
    public FirebaseUser getCurrentUser() {
        return authManager.getCurrentUser();
    }

    public Task<AuthResult> login(String email, String password) {
        return authManager.loginWithEmail(email, password);
    }

    /**
     * Đăng ký → tạo Auth account → tạo UserProfile document trên Firestore
     * với đầy đủ field (uid, name, email, createdAt, completedLessons, subjectProgress...).
     */
    public Task<AuthResult> register(String email, String password, String name) {
        return authManager.registerWithEmail(email, password)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        return Tasks.forException(task.getException());
                    }

                    AuthResult authResult = task.getResult();
                    FirebaseUser user = authResult.getUser();

                    if (user != null) {
                        UserProfile profile = new UserProfile(user.getUid(), name, email);
                        return firestoreManager.userDocument(user.getUid())
                                .set(profile)
                                .continueWithTask(firestoreTask -> {
                                    if (!firestoreTask.isSuccessful()) {
                                        Log.w(TAG, "Firestore profile save failed, Auth vẫn OK",
                                                firestoreTask.getException());
                                    }
                                    return Tasks.forResult(authResult);
                                });
                    }
                    return Tasks.forResult(authResult);
                });
    }

    /**
     * Google login → nếu user mới (chưa có document) → tạo UserProfile trên Firestore.
     */
    public Task<AuthResult> loginWithGoogle(String idToken) {
        return authManager.loginWithGoogle(idToken)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) return Tasks.forException(task.getException());

                    AuthResult authResult = task.getResult();
                    FirebaseUser user = authResult.getUser();
                    if (user != null) {
                        return firestoreManager.userDocument(user.getUid()).get()
                                .continueWithTask(docTask -> {
                                    if (docTask.isSuccessful() && !docTask.getResult().exists()) {
                                        UserProfile profile = new UserProfile(
                                                user.getUid(),
                                                user.getDisplayName(),
                                                user.getEmail()
                                        );
                                        if (user.getPhotoUrl() != null) {
                                            profile.setAvatarUrl(user.getPhotoUrl().toString());
                                        }
                                        return firestoreManager.userDocument(user.getUid())
                                                .set(profile)
                                                .continueWith(s -> authResult);
                                    }
                                    return Tasks.forResult(authResult);
                                });
                    }
                    return Tasks.forResult(authResult);
                });
    }

    /**
     * Lấy UserProfile từ Firestore.
     */
    public Task<UserProfile> getUserProfile(String uid) {
        return firestoreManager.userDocument(uid).get()
                .continueWith(task -> {
                    if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                        return task.getResult().toObject(UserProfile.class);
                    }
                    if (task.getException() != null) {
                        Log.e(TAG, "Failed to get user profile: " + uid, task.getException());
                    }
                    return null;
                });
    }

    /**
     * Cập nhật totalQuizzes và bestScore sau khi hoàn thành quiz.
     * Dùng FieldValue.increment để atomic update, tránh race condition.
     */
    public Task<Void> updateQuizStats(String uid, int score) {
        DocumentReference userDoc = firestoreManager.userDocument(uid);
        Map<String, Object> updates = new HashMap<>();
        updates.put("totalQuizzes", FieldValue.increment(1));

        return userDoc.get().continueWithTask(task -> {
            if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                Long currentBest = task.getResult().getLong("bestScore");
                int best = currentBest != null ? currentBest.intValue() : 0;
                if (score > best) {
                    updates.put("bestScore", score);
                }
            }
            updates.put("totalQuizzes", FieldValue.increment(1));
            return userDoc.update(updates);
        });
    }

    /**
     * Cập nhật subjectProgress khi hoàn thành lesson mới của một subject.
     */
    public Task<Void> incrementSubjectProgress(String uid, String subjectId) {
        return firestoreManager.userDocument(uid)
                .update("subjectProgress." + subjectId, FieldValue.increment(1));
    }

    public Task<Void> resetPassword(String email) {
        return authManager.sendPasswordResetEmail(email);
    }

    public Task<Void> changePassword(String currentPassword, String newPassword) {
        return authManager.changePassword(currentPassword, newPassword);
    }

    public Task<Void> updateUserProfile(String uid, Map<String, Object> updates) {
        return firestoreManager.userDocument(uid).update(updates);
    }

    public Task<Void> updateDisplayNameAndFirestore(String uid, String newName) {
        FirebaseUser user = authManager.getCurrentUser();
        if (user == null) return Tasks.forException(new Exception("User not authenticated"));

        UserProfileChangeRequest request = new UserProfileChangeRequest.Builder()
                .setDisplayName(newName)
                .build();
        return user.updateProfile(request)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) return Tasks.forException(task.getException());
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("name", newName);
                    return firestoreManager.userDocument(uid).update(updates);
                });
    }

    public Task<Uri> uploadAvatar(String uid, Uri imageUri) {
        StorageReference ref = FirebaseStorage.getInstance()
                .getReference("avatars/" + uid + ".jpg");
        return ref.putFile(imageUri)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) return Tasks.forException(task.getException());
                    return ref.getDownloadUrl();
                })
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) return Tasks.forException(task.getException());
                    Uri downloadUri = task.getResult();
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("avatarUrl", downloadUri.toString());
                    return firestoreManager.userDocument(uid).update(updates)
                            .continueWith(t -> downloadUri);
                });
    }

    public void logout() {
        authManager.logout();
    }
}