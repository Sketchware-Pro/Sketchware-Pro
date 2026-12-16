package pro.sketchware.fragments.settings.block.selector.details;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import pro.sketchware.databinding.LayoutBlockSelectorBinding;
import pro.sketchware.utility.UI;

public class BlockSelectorDetailsAdapter extends ListAdapter<String, BlockSelectorDetailsAdapter.BlockSelectorDetailsAdapterViewHolder> {
    private static final Object BACKGROUND_UPDATE = new Object();

    public final OnClickListener onClick;

    public BlockSelectorDetailsAdapter(OnClickListener onClick) {
        super(new BlockSelectorDetailsAdapterDiffCallback());
        this.onClick = onClick;
    }

    public interface OnClickListener {
        void onClick(String item, int position);
    }

    @NonNull
    @Override
    public BlockSelectorDetailsAdapterViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutBlockSelectorBinding binding = LayoutBlockSelectorBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new BlockSelectorDetailsAdapterViewHolder(binding, onClick);
    }

    @Override
    public void onBindViewHolder(@NonNull BlockSelectorDetailsAdapterViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (!payloads.isEmpty() && payloads.contains(BACKGROUND_UPDATE)) {
            holder.currentString = getItem(position);
            holder.itemView.setBackgroundResource(UI.getShapedBackgroundForList(getCurrentList(), position));
            return;
        }
        super.onBindViewHolder(holder, position, payloads);
    }

    @Override
    public void onBindViewHolder(@NonNull BlockSelectorDetailsAdapterViewHolder holder, int position) {
        holder.bind(getItem(position));
        holder.itemView.setBackgroundResource(UI.getShapedBackgroundForList(getCurrentList(), position));
    }

    // The item shape depends on the position (rounded top/bottom of the group),
    // so after a move or filter the backgrounds are re-applied with a payload
    // (notifyItemRangeChanged) instead of a full rebind.
    public void refreshItemBackgrounds() {
        notifyItemRangeChanged(0, getCurrentList().size(), BACKGROUND_UPDATE);
    }

    public static class BlockSelectorDetailsAdapterViewHolder extends RecyclerView.ViewHolder {
        public final LayoutBlockSelectorBinding binding;
        public final OnClickListener onClick;
        public String currentString;

        public BlockSelectorDetailsAdapterViewHolder(LayoutBlockSelectorBinding binding, OnClickListener onClick) {
            super(binding.getRoot());
            this.binding = binding;
            this.onClick = onClick;

            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (currentString != null && position != RecyclerView.NO_POSITION) {
                    onClick.onClick(currentString, position);
                }
            });
        }

        public void bind(String string) {
            currentString = string;
            binding.name.setText(string);
        }
    }

    public static class BlockSelectorDetailsAdapterDiffCallback extends DiffUtil.ItemCallback<String> {
        @Override
        public boolean areItemsTheSame(@NonNull String oldItem, @NonNull String newItem) {
            return oldItem.equals(newItem);
        }

        @Override
        public boolean areContentsTheSame(@NonNull String oldItem, @NonNull String newItem) {
            return oldItem.equals(newItem);
        }
    }
}
