package vn.edu.dlu.ctk47c.engmastery.data.remote;

import android.util.Log;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.MemoryCacheSettings;
import com.google.firebase.firestore.PersistentCacheSettings;
// kết nối firestore
/**
 * Singleton — điểm truy cập duy nhất cho Firestore.
 *
 * DEBUG TIP: Nếu dữ liệu không hiển thị, kiểm tra Logcat với tag "FirestoreManager".
 * Các lỗi thường gặp:
 *   - PERMISSION_DENIED  → Security Rules chặn read. Cập nhật Rules trong Firebase Console.
 *   - FAILED_PRECONDITION → Thiếu Composite Index. Mở link trong Logcat để tạo.
 *   - NOT_FOUND          → Collection chưa tồn tại. Chạy migration script.
 */
public class FirestoreManager {

    private static final String TAG = "FirestoreManager";
    private static FirestoreManager instance;
    private final FirebaseFirestore db;

    private FirestoreManager() {
        db = FirebaseFirestore.getInstance();

        // Sử dụng API mới (SDK 24.4+) thay vì setPersistenceEnabled() deprecated
        FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build();
        // tải dữ liệu xuống local
        db.setFirestoreSettings(settings);

        Log.d(TAG, "FirestoreManager initialized. Project: " + db.getApp().getName());
    }

    public static synchronized FirestoreManager getInstance() {
        if (instance == null) {
            instance = new FirestoreManager();
        }
        return instance;
    }

    public FirebaseFirestore getDb() { return db; }

    // ── Collection shortcuts ─────────────────────────────────────────────────

    public CollectionReference usersCollection() {
        return db.collection("users");
    }

    public DocumentReference userDocument(String uid) {
        Log.d(TAG, "userDocument uid=" + uid);
        return db.collection("users").document(uid);
    }

    public CollectionReference lessonsCollection() {
        Log.d(TAG, "lessonsCollection() queried");
        return db.collection("lessons");
    }

    public DocumentReference lessonDocument(String lessonId) {
        return db.collection("lessons").document(lessonId);
    }

    public CollectionReference questionsCollection() {
        Log.d(TAG, "questionsCollection() queried");
        return db.collection("questions");
    }

    public CollectionReference userHistoryCollection(String uid) {
        return db.collection("users").document(uid).collection("history");
    }
}
