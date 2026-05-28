package vn.edu.dlu.ctk47c.engmastery.data.remote;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
//Wrapper Firebase Auth (login, register, Google, đổi mật khẩu) xác thực người dùng
public class FirebaseAuthManager {
    private static FirebaseAuthManager instance;
    private final FirebaseAuth mAuth;

    private FirebaseAuthManager() {
        mAuth = FirebaseAuth.getInstance();
    }

    public static synchronized FirebaseAuthManager getInstance() {
        if (instance == null) {
            instance = new FirebaseAuthManager();
        }
        return instance;
    }

    public FirebaseUser getCurrentUser() {
        return mAuth.getCurrentUser();
    }

    public Task<AuthResult> loginWithEmail(String email, String password) {
        return mAuth.signInWithEmailAndPassword(email, password);
    }

    public Task<AuthResult> registerWithEmail(String email, String password) {
        return mAuth.createUserWithEmailAndPassword(email, password);
    }

    public Task<AuthResult> loginWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        return mAuth.signInWithCredential(credential);
    }

    public Task<Void> sendPasswordResetEmail(String email) {
        return mAuth.sendPasswordResetEmail(email);
    }

    public Task<Void> changePassword(String currentPassword, String newPassword) {
        FirebaseUser user = mAuth.getCurrentUser();

        // Kiểm tra an toàn: Người dùng phải đang đăng nhập
        if (user == null || user.getEmail() == null) {
            return Tasks.forException(new Exception("Người dùng chưa được xác thực hoặc phiên đăng nhập hết hạn"));
        }


        if (newPassword == null || newPassword.trim().isEmpty()) {
            return Tasks.forException(new Exception("Mật khẩu mới không được để trống"));
        }


        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), currentPassword);


        return user.reauthenticate(credential)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        return Tasks.forException(task.getException());
                    }
                    return user.updatePassword(newPassword);
                });
    }

    public void logout() {
        mAuth.signOut();
    }
}