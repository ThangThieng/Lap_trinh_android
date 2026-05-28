package vn.edu.dlu.ctk47c.engmastery.ui.home;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import vn.edu.dlu.ctk47c.engmastery.data.model.Subject;
import vn.edu.dlu.ctk47c.engmastery.databinding.ItemSubjectBinding;

public class SubjectAdapter extends ListAdapter<Subject, SubjectAdapter.SubjectViewHolder> {

    private final OnSubjectClickListener listener;

    public interface OnSubjectClickListener {
        void onSubjectClick(Subject subject);
    }

    public SubjectAdapter(OnSubjectClickListener listener) {
        super(new DiffUtil.ItemCallback<Subject>() {
            @Override
            public boolean areItemsTheSame(@NonNull Subject oldItem, @NonNull Subject newItem) {
                return oldItem.getId().equals(newItem.getId());
            }

            @Override
            public boolean areContentsTheSame(@NonNull Subject oldItem, @NonNull Subject newItem) {
                return oldItem.getTitle().equals(newItem.getTitle()) &&
                       oldItem.getProgress() == newItem.getProgress();
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public SubjectViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSubjectBinding binding = ItemSubjectBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new SubjectViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull SubjectViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    class SubjectViewHolder extends RecyclerView.ViewHolder {
        private final ItemSubjectBinding binding;

        SubjectViewHolder(ItemSubjectBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Subject subject) {
            binding.tvSubjectTitle.setText(subject.getTitle());

            // Set icon resource
            if (subject.getIconResId() != 0) {
                binding.imgSubjectIcon.setImageResource(subject.getIconResId());
            }

            // Set icon background color as rounded rectangle
            int color = subject.getSubjectColor();
            if (color != 0) {
                float density = binding.getRoot().getContext().getResources().getDisplayMetrics().density;
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.RECTANGLE);
                bg.setCornerRadius(12 * density);
                bg.setColor(color);
                binding.layoutIconBg.setBackground(bg);

                // Match progress bar and percentage text color to subject color
                binding.progressSubject.setIndicatorColor(color);
                binding.tvProgressPercent.setTextColor(color);
                // 20% opacity track: keep RGB, set alpha to 0x33
                int trackColor = (color & 0x00FFFFFF) | 0x33000000;
                binding.progressSubject.setTrackColor(trackColor);
            }

            // Set progress
            int progress = subject.getProgress();
            binding.progressSubject.setProgressCompat(progress, true);
            binding.tvProgressPercent.setText(progress + "%");

            binding.getRoot().setOnClickListener(v -> listener.onSubjectClick(subject));
        }
    }
}
