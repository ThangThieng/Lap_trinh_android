package vn.edu.dlu.ctk47c.engmastery.ui.history;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.util.ArrayList;
import java.util.List;
import vn.edu.dlu.ctk47c.engmastery.data.model.HistoryItem;
import vn.edu.dlu.ctk47c.engmastery.data.repository.HistoryRepository;

public class HistoryViewModel extends ViewModel {

    private final MutableLiveData<List<HistoryItem>> historyItems = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final HistoryRepository repository = HistoryRepository.getInstance();

    public LiveData<List<HistoryItem>> getHistoryItems() { return historyItems; }
    public LiveData<Boolean> getIsLoading() { return isLoading; }

    public void loadHistory(String userId) {
        isLoading.setValue(true);
        repository.getUserHistory(userId)
                .addOnSuccessListener(items -> {
                    isLoading.postValue(false);
                    historyItems.postValue(items);
                })
                .addOnFailureListener(e -> {
                    isLoading.postValue(false);
                    historyItems.postValue(new ArrayList<>());
                });
    }
}
