package pro.sketchware.fragments.settings.block.selector;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import pro.sketchware.databinding.LayoutBlockSelectorBinding;
import pro.sketchware.utility.UI;

public class BlockSelectorAdapter extends ListAdapter<Selector, BlockSelectorAdapter.BlockSelectorAdapterViewHolder> {
    private static final Object BACKGROUND_UPDATE = new Object();

    public final OnClickListener onClick;
    public final OnLongClickListener onLongClick;

    public BlockSelectorAdapter(OnClickListener onClick, OnLongClickListener onLongClick) {
        super(new BlockSelectorAdapterDiffCallback());
        this.onClick = onClick;
        this.onLongClick = onLongClick;
    }

    @NonNull
    @Override
    public BlockSelectorAdapterViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutBlockSelectorBinding binding = LayoutBlockSelectorBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new BlockSelectorAdapterViewHolder(binding, onClick, onLongClick);
    }

    @Override
    public void onBindViewHolder(@NonNull BlockSelectorAdapterViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (!payloads.isEmpty() && payloads.contains(BACKGROUND_UPDATE)) {
            holder.currentSelector = getItem(position);
            holder.itemView.setBackgroundResource(UI.getShapedBackgroundForList(getCurrentList(), position));
            return;
        }
        super.onBindViewHolder(holder, position, payloads);
    }

    @Override
    public void onBindViewHolder(@NonNull BlockSelectorAdapterViewHolder holder, int position) {
        holder.bind(getItem(position));
        holder.itemView.setBackgroundResource(UI.getShapedBackgroundForList(getCurrentList(), position));
    }

    // The item shape depends on the position (rounded top/bottom of the group),
    // so after a move or filter the backgrounds are re-applied with a payload
    // (notifyItemRangeChanged) instead of a full rebind.
    public void refreshItemBackgrounds() {
        notifyItemRangeChanged(0, getCurrentList().size(), BACKGROUND_UPDATE);
    }

    public interface OnClickListener {
        void onClick(Selector selector, int position);
    }

    public interface OnLongClickListener {
        void onLongClick(Selector selector, int position);
    }

    public static class BlockSelectorAdapterViewHolder extends RecyclerView.ViewHolder {
        public final LayoutBlockSelectorBinding binding;
        public final OnClickListener onClick;
        public final OnLongClickListener onLongClick;
        public Selector currentSelector;

        public BlockSelectorAdapterViewHolder(LayoutBlockSelectorBinding binding, OnClickListener onClick, OnLongClickListener onLongClick) {
            super(binding.getRoot());
            this.binding = binding;
            this.onClick = onClick;
            this.onLongClick = onLongClick;

            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (currentSelector != null && position != RecyclerView.NO_POSITION) {
                    onClick.onClick(currentSelector, position);
                }
            });

            itemView.setOnLongClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (currentSelector != null && position != RecyclerView.NO_POSITION) {
                    onLongClick.onLongClick(currentSelector, position);
                }
                return true;
            });
        }

        public void bind(Selector selector) {
            currentSelector = selector;
            binding.name.setText(selector.getName());
        }
    }

    public static class BlockSelectorAdapterDiffCallback extends DiffUtil.ItemCallback<Selector> {
        @Override
        public boolean areItemsTheSame(@NonNull Selector oldItem, @NonNull Selector newItem) {
            return oldItem.getName().equals(newItem.getName());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Selector oldItem, @NonNull Selector newItem) {
            return oldItem.equals(newItem);
        }
    }
}
