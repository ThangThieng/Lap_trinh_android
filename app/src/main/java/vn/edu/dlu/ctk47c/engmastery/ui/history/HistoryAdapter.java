package vn.edu.dlu.ctk47c.engmastery.ui.history;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import vn.edu.dlu.ctk47c.engmastery.data.model.HistoryItem;
import vn.edu.dlu.ctk47c.engmastery.databinding.ItemHistoryBinding;

public class HistoryAdapter extends ListAdapter<HistoryItem, HistoryAdapter.HistoryViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(HistoryItem item);
    }

    private static final SimpleDateFormat DATE_FMT =
            new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.ENGLISH);

    private OnItemClickListener clickListener;

    public HistoryAdapter() {
        super(new DiffUtil.ItemCallback<HistoryItem>() {
            @Override
            public boolean areItemsTheSame(@NonNull HistoryItem o, @NonNull HistoryItem n) {
                return o.getId() != null && o.getId().equals(n.getId());
            }

            @Override
            public boolean areContentsTheSame(@NonNull HistoryItem o, @NonNull HistoryItem n) {
                return o.getCorrectCount() == n.getCorrectCount() &&
                       o.getTotalQuestions() == n.getTotalQuestions();
            }
        });
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.clickListener = listener;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new HistoryViewHolder(
                ItemHistoryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        HistoryItem item = getItem(position);
        holder.bind(item);
        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onItemClick(item);
        });
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        private final ItemHistoryBinding binding;

        HistoryViewHolder(ItemHistoryBinding b) {
            super(b.getRoot());
            this.binding = b;
        }

        void bind(HistoryItem item) {
            binding.tvHistoryTitle.setText(item.getDisplayTitle());
            binding.tvHistoryScore.setText(item.getScoreDisplay());

            if (item.getDate() != null) {
                Date d = item.getDate().toDate();
                binding.tvHistoryDate.setText(DATE_FMT.format(d));
            } else {
                binding.tvHistoryDate.setText("");
            }
        }
    }
}
