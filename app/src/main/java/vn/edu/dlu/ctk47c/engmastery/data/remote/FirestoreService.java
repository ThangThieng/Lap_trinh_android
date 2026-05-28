package vn.edu.dlu.ctk47c.engmastery.data.remote;

import android.util.Log;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
// các quy tắc đọc và ghi đè trong Firestore
/**
 * Service CRUD tổng quát cho Firestore.
 * Cung cấp các hàm addDocument, getDocuments, getDocumentById,
 * updateDocument, deleteDocument với try-catch và logging rõ ràng.
 */
public class FirestoreService {

    private static final String TAG = "FirestoreService";
    private static FirestoreService instance;
    private final FirebaseFirestore db;

    private FirestoreService() {
        db = FirestoreManager.getInstance().getDb();
    }

    public static synchronized FirestoreService getInstance() {
        if (instance == null) {
            instance = new FirestoreService();
        }
        return instance;
    }

    // ======================== CREATE ========================

    /**
     * Thêm document với ID tự động sinh bởi Firestore.
     * @return Task chứa DocumentReference của document vừa tạo
     */
    public Task<DocumentReference> addDocument(String collectionPath, Object data) {
        try {
            return db.collection(collectionPath)
                    .add(data)
                    .addOnSuccessListener(docRef ->
                            Log.d(TAG, "Document added: " + collectionPath + "/" + docRef.getId()))
                    .addOnFailureListener(e ->
                            Log.e(TAG, "Failed to add document to " + collectionPath, e));
        } catch (Exception e) {
            Log.e(TAG, "Exception in addDocument", e);
            return Tasks.forException(e);
        }
    }

    /**
     * Thêm document với Map data và ID tự động.
     */
    public Task<DocumentReference> addDocument(String collectionPath, Map<String, Object> data) {
        try {
            return db.collection(collectionPath)
                    .add(data)
                    .addOnSuccessListener(docRef ->
                            Log.d(TAG, "Document added: " + collectionPath + "/" + docRef.getId()))
                    .addOnFailureListener(e ->
                            Log.e(TAG, "Failed to add document to " + collectionPath, e));
        } catch (Exception e) {
            Log.e(TAG, "Exception in addDocument (Map)", e);
            return Tasks.forException(e);
        }
    }

    /**
     * Tạo/ghi đè document với ID chỉ định.
     */
    public Task<Void> setDocument(String collectionPath, String documentId, Object data) {
        try {
            return db.collection(collectionPath).document(documentId)
                    .set(data)
                    .addOnSuccessListener(unused ->
                            Log.d(TAG, "Document set: " + collectionPath + "/" + documentId))
                    .addOnFailureListener(e ->
                            Log.e(TAG, "Failed to set document " + collectionPath + "/" + documentId, e));
        } catch (Exception e) {
            Log.e(TAG, "Exception in setDocument", e);
            return Tasks.forException(e);
        }
    }

    /**
     * Tạo/merge document — chỉ cập nhật các field được truyền vào, giữ nguyên field cũ.
     */
    public Task<Void> setDocumentMerge(String collectionPath, String documentId, Object data) {
        try {
            return db.collection(collectionPath).document(documentId)
                    .set(data, SetOptions.merge())
                    .addOnSuccessListener(unused ->
                            Log.d(TAG, "Document merged: " + collectionPath + "/" + documentId))
                    .addOnFailureListener(e ->
                            Log.e(TAG, "Failed to merge document " + collectionPath + "/" + documentId, e));
        } catch (Exception e) {
            Log.e(TAG, "Exception in setDocumentMerge", e);
            return Tasks.forException(e);
        }
    }

    // ======================== READ ========================

    /**
     * Lấy tất cả documents trong một collection.
     * @param clazz Class để Firestore tự deserialize (ví dụ: Lesson.class)
     */
    public <T> Task<List<T>> getDocuments(String collectionPath, Class<T> clazz) {
        try {
            return db.collection(collectionPath).get()
                    .continueWith(task -> {
                        List<T> results = new ArrayList<>();
                        if (task.isSuccessful() && task.getResult() != null) {
                            for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                                T item = doc.toObject(clazz);
                                if (item != null) results.add(item);
                            }
                        } else if (task.getException() != null) {
                            Log.e(TAG, "Failed to get documents from " + collectionPath, task.getException());
                        }
                        return results;
                    });
        } catch (Exception e) {
            Log.e(TAG, "Exception in getDocuments", e);
            return Tasks.forException(e);
        }
    }

    /**
     * Lấy documents với điều kiện query (where, orderBy...).
     * Dùng queryBuilder để xây dựng query trước khi gọi.
     */
    public <T> Task<List<T>> getDocuments(Query query, Class<T> clazz) {
        try {
            return query.get()
                    .continueWith(task -> {
                        List<T> results = new ArrayList<>();
                        if (task.isSuccessful() && task.getResult() != null) {
                            for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                                T item = doc.toObject(clazz);
                                if (item != null) results.add(item);
                            }
                        } else if (task.getException() != null) {
                            Log.e(TAG, "Failed to execute query", task.getException());
                        }
                        return results;
                    });
        } catch (Exception e) {
            Log.e(TAG, "Exception in getDocuments (query)", e);
            return Tasks.forException(e);
        }
    }

    /**
     * Lấy một document theo ID.
     */
    public <T> Task<T> getDocumentById(String collectionPath, String documentId, Class<T> clazz) {
        try {
            return db.collection(collectionPath).document(documentId).get()
                    .continueWith(task -> {
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                            return task.getResult().toObject(clazz);
                        }
                        if (task.getException() != null) {
                            Log.e(TAG, "Failed to get " + collectionPath + "/" + documentId, task.getException());
                        }
                        return null;
                    });
        } catch (Exception e) {
            Log.e(TAG, "Exception in getDocumentById", e);
            return Tasks.forException(e);
        }
    }

    /**
     * Lấy raw DocumentSnapshot (khi cần truy cập field thủ công).
     */
    public Task<DocumentSnapshot> getDocumentSnapshot(String collectionPath, String documentId) {
        try {
            return db.collection(collectionPath).document(documentId).get()
                    .addOnFailureListener(e ->
                            Log.e(TAG, "Failed to get snapshot " + collectionPath + "/" + documentId, e));
        } catch (Exception e) {
            Log.e(TAG, "Exception in getDocumentSnapshot", e);
            return Tasks.forException(e);
        }
    }

    /**
     * Lấy raw QuerySnapshot cho subcollection.
     */
    public Task<QuerySnapshot> getSubcollection(String parentPath, String documentId, String subcollection) {
        try {
            return db.collection(parentPath).document(documentId)
                    .collection(subcollection).get()
                    .addOnFailureListener(e ->
                            Log.e(TAG, "Failed to get subcollection " + parentPath + "/" + documentId + "/" + subcollection, e));
        } catch (Exception e) {
            Log.e(TAG, "Exception in getSubcollection", e);
            return Tasks.forException(e);
        }
    }

    // ======================== UPDATE ========================

    /**
     * Cập nhật các field cụ thể của document.
     */
    public Task<Void> updateDocument(String collectionPath, String documentId, Map<String, Object> updates) {
        try {
            return db.collection(collectionPath).document(documentId)
                    .update(updates)
                    .addOnSuccessListener(unused ->
                            Log.d(TAG, "Document updated: " + collectionPath + "/" + documentId))
                    .addOnFailureListener(e ->
                            Log.e(TAG, "Failed to update " + collectionPath + "/" + documentId, e));
        } catch (Exception e) {
            Log.e(TAG, "Exception in updateDocument", e);
            return Tasks.forException(e);
        }
    }

    /**
     * Cập nhật một field duy nhất.
     */
    public Task<Void> updateField(String collectionPath, String documentId, String field, Object value) {
        try {
            return db.collection(collectionPath).document(documentId)
                    .update(field, value)
                    .addOnSuccessListener(unused ->
                            Log.d(TAG, "Field updated: " + collectionPath + "/" + documentId + "." + field))
                    .addOnFailureListener(e ->
                            Log.e(TAG, "Failed to update field " + field, e));
        } catch (Exception e) {
            Log.e(TAG, "Exception in updateField", e);
            return Tasks.forException(e);
        }
    }

    // ======================== DELETE ========================

    /**
     * Xoá document theo ID.
     */
    public Task<Void> deleteDocument(String collectionPath, String documentId) {
        try {
            return db.collection(collectionPath).document(documentId)
                    .delete()
                    .addOnSuccessListener(unused ->
                            Log.d(TAG, "Document deleted: " + collectionPath + "/" + documentId))
                    .addOnFailureListener(e ->
                            Log.e(TAG, "Failed to delete " + collectionPath + "/" + documentId, e));
        } catch (Exception e) {
            Log.e(TAG, "Exception in deleteDocument", e);
            return Tasks.forException(e);
        }
    }

    // ======================== UTILITY ========================

    /**
     * Trả về CollectionReference để xây dựng custom query.
     */
    public CollectionReference getCollection(String collectionPath) {
        return db.collection(collectionPath);
    }

    /**
     * Trả về DocumentReference.
     */
    public DocumentReference getDocumentRef(String collectionPath, String documentId) {
        return db.collection(collectionPath).document(documentId);
    }
}
