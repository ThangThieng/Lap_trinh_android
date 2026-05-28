package vn.edu.dlu.ctk47c.engmastery.ui.study;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import java.util.HashSet;
import java.util.Set;
import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.data.model.Lesson;
import vn.edu.dlu.ctk47c.engmastery.databinding.ItemLessonBinding;

public class LessonAdapter extends ListAdapter<Lesson, LessonAdapter.LessonViewHolder> {

    private final OnLessonClickListener listener;
    private Set<String> completedIds = new HashSet<>();

    public interface OnLessonClickListener {
        void onLessonClick(Lesson lesson);
    }

    public LessonAdapter(OnLessonClickListener listener) {
        super(new DiffUtil.ItemCallback<Lesson>() {
            @Override
            public boolean areItemsTheSame(@NonNull Lesson oldItem, @NonNull Lesson newItem) {
                return oldItem.getId().equals(newItem.getId());
            }

            @Override
            public boolean areContentsTheSame(@NonNull Lesson oldItem, @NonNull Lesson newItem) {
                return oldItem.getTitle().equals(newItem.getTitle()) &&
                       oldItem.getOrder() == newItem.getOrder();
            }
        });
        this.listener = listener;
    }

    public void setCompletedIds(Set<String> completedIds) {
        this.completedIds = completedIds != null ? completedIds : new HashSet<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LessonViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemLessonBinding binding = ItemLessonBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new LessonViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull LessonViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    class LessonViewHolder extends RecyclerView.ViewHolder {
        private final ItemLessonBinding binding;

        LessonViewHolder(ItemLessonBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Lesson lesson) {
            int num = lesson.getOrder();
            binding.tvLessonOrder.setText(String.valueOf(num));
            // Format: "Lesson 1: Title"
            binding.tvLessonTitle.setText("Lesson " + num + ": " + lesson.getTitle());

            if (lesson.getDescription() != null && !lesson.getDescription().isEmpty()) {
                binding.tvLessonDesc.setVisibility(View.VISIBLE);
                binding.tvLessonDesc.setText(lesson.getDescription());
            } else {
                binding.tvLessonDesc.setVisibility(View.GONE);
            }

            boolean done = completedIds.contains(lesson.getId());
            binding.imgStatus.setImageResource(done ? R.drawable.ic_check_circle : R.drawable.ic_play_circle);

            binding.getRoot().setOnClickListener(v -> listener.onLessonClick(lesson));
        }
    }
}
