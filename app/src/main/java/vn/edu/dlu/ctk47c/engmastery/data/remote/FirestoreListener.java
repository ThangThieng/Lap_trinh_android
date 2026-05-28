package vn.edu.dlu.ctk47c.engmastery.data.remote;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
// lắng nghe thay đổi real-time trong Firestore
/**
 * Real-time Firestore listener — tương đương onSnapshot trong Firebase Web SDK
 * hoặc useFirestore hook trong React.
 *
 * Cung cấp LiveData tự động cập nhật khi dữ liệu Firestore thay đổi,
 * kèm trạng thái loading/error.
 *
 * Sử dụng trong ViewModel:
 *   FirestoreListener<Lesson> listener = new FirestoreListener<>();
 *   listener.listenCollection(query, Lesson.class);
 *   // Observe: listener.getData(), listener.getIsLoading(), listener.getError()
 *   // Cleanup: listener.stopListening() trong onCleared()
 */
public class FirestoreListener<T> {

    private static final String TAG = "FirestoreListener";

    private final MutableLiveData<List<T>> data = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<T> singleData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    private ListenerRegistration registration;

    public LiveData<List<T>> getData() { return data; }
    public LiveData<T> getSingleData() { return singleData; }
    public LiveData<Boolean> getIsLoading() { return isLoading; }
    public LiveData<String> getError() { return error; }

    /**
     * Lắng nghe real-time một collection/query.
     * Mỗi khi có document thêm/sửa/xoá → LiveData tự động cập nhật.
     */
    public void listenCollection(Query query, Class<T> clazz) {
        stopListening();
        isLoading.setValue(true);
        error.setValue(null);

        registration = query.addSnapshotListener((snapshots, e) -> {
            isLoading.postValue(false);

            if (e != null) {
                Log.e(TAG, "Collection listener error", e);
                error.postValue(e.getMessage());
                return;
            }

            if (snapshots != null) {
                List<T> results = new ArrayList<>();
                for (QueryDocumentSnapshot doc : snapshots) {
                    T item = doc.toObject(clazz);
                    results.add(item);
                }
                data.postValue(results);
                error.postValue(null);
            }
        });
    }

    /**
     * Lắng nghe real-time một collection với path string.
     */
    public void listenCollection(String collectionPath, Class<T> clazz) {
        listenCollection(
                FirestoreManager.getInstance().getDb().collection(collectionPath),
                clazz
        );
    }

    /**
     * Lắng nghe real-time một document duy nhất.
     */
    public void listenDocument(DocumentReference docRef, Class<T> clazz) {
        stopListening();
        isLoading.setValue(true);
        error.setValue(null);

        registration = docRef.addSnapshotListener((snapshot, e) -> {
            isLoading.postValue(false);

            if (e != null) {
                Log.e(TAG, "Document listener error", e);
                error.postValue(e.getMessage());
                return;
            }

            if (snapshot != null && snapshot.exists()) {
                T item = snapshot.toObject(clazz);
                singleData.postValue(item);
                error.postValue(null);
            } else {
                singleData.postValue(null);
            }
        });
    }

    /**
     * Lắng nghe real-time một document với path string.
     */
    public void listenDocument(String collectionPath, String documentId, Class<T> clazz) {
        listenDocument(
                FirestoreManager.getInstance().getDb().collection(collectionPath).document(documentId),
                clazz
        );
    }

    /**
     * Dừng listener — GỌI TRONG onCleared() của ViewModel để tránh memory leak.
     */
    public void stopListening() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }
}
