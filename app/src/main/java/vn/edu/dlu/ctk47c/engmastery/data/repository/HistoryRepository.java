package vn.edu.dlu.ctk47c.engmastery.data.repository;

import android.util.Log;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

import vn.edu.dlu.ctk47c.engmastery.data.model.HistoryItem;
import vn.edu.dlu.ctk47c.engmastery.data.remote.FirestoreManager;
// Lưu lịch sử làm bài
public class HistoryRepository {

    private static final String TAG = "HistoryRepository";
    private static HistoryRepository instance;
    private final FirestoreManager firestoreManager;

    private HistoryRepository() {
        firestoreManager = FirestoreManager.getInstance();
    }

    public static synchronized HistoryRepository getInstance() {
        if (instance == null) instance = new HistoryRepository();
        return instance;
    }

    public Task<List<HistoryItem>> getUserHistory(String userId) {
        return firestoreManager.userHistoryCollection(userId)
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .continueWith(task -> {
                    List<HistoryItem> items = new ArrayList<>();
                    if (task.isSuccessful() && task.getResult() != null) {
                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            HistoryItem item = doc.toObject(HistoryItem.class);
                            item.setId(doc.getId());
                            items.add(item);
                        }
                    } else if (task.getException() != null) {
                        Log.e(TAG, "Failed to load history for user: " + userId,
                                task.getException());
                    }
                    return items;
                });
    }
}
