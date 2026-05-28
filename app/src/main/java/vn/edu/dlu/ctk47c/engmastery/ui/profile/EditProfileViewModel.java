package vn.edu.dlu.ctk47c.engmastery.ui.profile;

import android.net.Uri;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

import java.util.HashMap;
import java.util.Map;

import vn.edu.dlu.ctk47c.engmastery.data.model.UserProfile;
import vn.edu.dlu.ctk47c.engmastery.data.repository.UserRepository;

public class EditProfileViewModel extends ViewModel {

    public enum State { IDLE, LOADING, SUCCESS, ERROR }

    private final UserRepository userRepository = UserRepository.getInstance();

    private final MutableLiveData<UserProfile> profile = new MutableLiveData<>();
    private final MutableLiveData<State> saveState = new MutableLiveData<>(State.IDLE);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<State> avatarState = new MutableLiveData<>(State.IDLE);
    private final MutableLiveData<String> avatarUrl = new MutableLiveData<>();

    public LiveData<UserProfile> getProfile() { return profile; }
    public LiveData<State> getSaveState() { return saveState; }
    public LiveData<String> getErrorMessage() { return errorMessage; }
    public LiveData<State> getAvatarState() { return avatarState; }
    public LiveData<String> getAvatarUrl() { return avatarUrl; }

    public void loadProfile() {
        FirebaseUser user = userRepository.getCurrentUser();
        if (user == null) return;

        userRepository.getUserProfile(user.getUid()).addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                profile.postValue(task.getResult());
            }
        });
    }

    public void saveProfile(String name, String dateOfBirth, String gender) {
        FirebaseUser user = userRepository.getCurrentUser();
        if (user == null) return;

        if (name == null || name.trim().isEmpty()) {
            errorMessage.postValue("name_empty");
            return;
        }

        saveState.setValue(State.LOADING);

        Map<String, Object> updates = new HashMap<>();
        updates.put("name", name.trim());
        if (dateOfBirth != null) updates.put("dateOfBirth", dateOfBirth);
        if (gender != null) updates.put("gender", gender);

        userRepository.updateDisplayNameAndFirestore(user.getUid(), name.trim())
                .continueWithTask(task -> {
                    if (!task.isSuccessful() && task.getException() != null) {
                        throw task.getException();
                    }
                    Map<String, Object> extraUpdates = new HashMap<>();
                    if (dateOfBirth != null) extraUpdates.put("dateOfBirth", dateOfBirth);
                    if (gender != null) extraUpdates.put("gender", gender);
                    if (!extraUpdates.isEmpty()) {
                        return userRepository.updateUserProfile(user.getUid(), extraUpdates);
                    }
                    return null;
                })
                .addOnSuccessListener(unused -> saveState.postValue(State.SUCCESS))
                .addOnFailureListener(e -> {
                    saveState.postValue(State.ERROR);
                    errorMessage.postValue(e.getMessage());
                });
    }

    public void uploadAvatar(Uri imageUri) {
        FirebaseUser user = userRepository.getCurrentUser();
        if (user == null) return;

        avatarState.setValue(State.LOADING);

        userRepository.uploadAvatar(user.getUid(), imageUri)
                .addOnSuccessListener(downloadUri -> {
                    avatarUrl.postValue(downloadUri.toString());
                    UserProfileChangeRequest request = new UserProfileChangeRequest.Builder()
                            .setPhotoUri(downloadUri)
                            .build();
                    user.updateProfile(request);
                    avatarState.postValue(State.SUCCESS);
                })
                .addOnFailureListener(e -> {
                    avatarState.postValue(State.ERROR);
                    errorMessage.postValue(e.getMessage());
                });
    }

    public void resetState() {
        saveState.setValue(State.IDLE);
        avatarState.setValue(State.IDLE);
    }
}
