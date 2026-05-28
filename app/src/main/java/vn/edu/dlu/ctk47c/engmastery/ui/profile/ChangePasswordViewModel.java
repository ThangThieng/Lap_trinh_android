package vn.edu.dlu.ctk47c.engmastery.ui.profile;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;

import vn.edu.dlu.ctk47c.engmastery.data.repository.UserRepository;

public class ChangePasswordViewModel extends ViewModel {

    public enum State { IDLE, LOADING, SUCCESS, ERROR }

    private final UserRepository userRepository = UserRepository.getInstance();

    private final MutableLiveData<State> changeState = new MutableLiveData<>(State.IDLE);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public LiveData<State> getChangeState() { return changeState; }
    public LiveData<String> getErrorMessage() { return errorMessage; }

    public void changePassword(String oldPassword, String newPassword, String confirmPassword) {
        if (oldPassword == null || oldPassword.isEmpty()) {
            errorMessage.setValue("old_empty");
            return;
        }
        if (newPassword == null || newPassword.isEmpty()) {
            errorMessage.setValue("new_empty");
            return;
        }
        if (newPassword.length() < 6) {
            errorMessage.setValue("new_short");
            return;
        }
        if (confirmPassword == null || confirmPassword.isEmpty()) {
            errorMessage.setValue("confirm_empty");
            return;
        }
        if (!newPassword.equals(confirmPassword)) {
            errorMessage.setValue("not_match");
            return;
        }
        if (oldPassword.equals(newPassword)) {
            errorMessage.setValue("same_password");
            return;
        }

        changeState.setValue(State.LOADING);

        userRepository.changePassword(oldPassword, newPassword)
                .addOnSuccessListener(unused -> changeState.postValue(State.SUCCESS))
                .addOnFailureListener(e -> {
                    changeState.postValue(State.ERROR);
                    if (e instanceof FirebaseAuthInvalidCredentialsException) {
                        errorMessage.postValue("wrong_old_password");
                    } else {
                        errorMessage.postValue(e.getMessage());
                    }
                });
    }

    public void resetState() {
        changeState.setValue(State.IDLE);
    }
}
