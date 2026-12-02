package pro.sketchware.activities.filemanager;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import com.bumptech.glide.Glide;
import com.google.android.material.color.MaterialColors;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import pro.sketchware.R;
import pro.sketchware.databinding.ItemFileTreeBinding;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.SketchwareUtil;

public class FileTreeAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private final List<FileTreeNode> nodes = new ArrayList<>();
    private final int basePaddingStartPx;
    private final int indentStepPx;
    private File selectedTargetDir;

    public FileTreeAdapter(Context context) {
        this.inflater = LayoutInflater.from(context);
        this.basePaddingStartPx = SketchwareUtil.dpToPx(10);
        this.indentStepPx = SketchwareUtil.dpToPx(20);
    }

    public void setNodes(List<FileTreeNode> newNodes, File selectedTargetDir) {
        this.nodes.clear();
        this.nodes.addAll(newNodes);
        this.selectedTargetDir = selectedTargetDir;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return nodes.size();
    }

    @Override
    public FileTreeNode getItem(int position) {
        return nodes.get(position);
    }

    @Override
    public long getItemId(int position) {
        return nodes.get(position).file.getAbsolutePath().hashCode();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            ItemFileTreeBinding binding = ItemFileTreeBinding.inflate(inflater, parent, false);
            holder = new ViewHolder(binding);
            convertView = binding.getRoot();
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        FileTreeNode node = getItem(position);
        ItemFileTreeBinding b = holder.binding;

        int padStart = basePaddingStartPx + (node.depth * indentStepPx);
        b.rowContainer.setPaddingRelative(
                padStart,
                b.rowContainer.getPaddingTop(),
                b.rowContainer.getPaddingEnd(),
                b.rowContainer.getPaddingBottom()
        );

        b.tvName.setText(node.file.getName());
        b.tvSubtitle.setText(node.subtitle);

        if (node.isDirectory) {
            b.ivExpandArrow.setVisibility(node.hasChildren ? View.VISIBLE : View.INVISIBLE);
            b.ivExpandArrow.setRotation(node.isExpanded ? 90f : 0f);
            b.ivIcon.setColorFilter(MaterialColors.getColor(b.ivIcon, R.attr.colorPrimary));
            b.ivIcon.setImageResource(R.drawable.ic_mtrl_folder);
        } else {
            b.ivExpandArrow.setVisibility(View.INVISIBLE);
            b.ivExpandArrow.setRotation(0f);
            bindFileIcon(b, node.file);
        }

        boolean isTarget = node.isDirectory
                && selectedTargetDir != null
                && node.file.getAbsolutePath().equals(selectedTargetDir.getAbsolutePath());
        b.tvTargetBadge.setVisibility(isTarget ? View.VISIBLE : View.GONE);
        b.tvTargetBadge.setText("Target");

        return convertView;
    }

    private void bindFileIcon(ItemFileTreeBinding b, File file) {
        String name = file.getName().toLowerCase();
        b.ivIcon.clearColorFilter();

        if (name.endsWith(".java")) {
            b.ivIcon.setImageResource(R.drawable.ic_mtrl_java);
            b.ivIcon.setColorFilter(MaterialColors.getColor(b.ivIcon, R.attr.colorOnSurfaceVariant));
        } else if (name.endsWith(".kt") || name.endsWith(".kts")) {
            b.ivIcon.setImageResource(R.drawable.ic_mtrl_kotlin);
            b.ivIcon.setColorFilter(MaterialColors.getColor(b.ivIcon, R.attr.colorOnSurfaceVariant));
        } else if (name.endsWith(".xml") || name.endsWith(".gradle") || name.endsWith(".json")
                || name.endsWith(".properties") || name.endsWith(".pro") || name.endsWith(".yml")
                || name.endsWith(".yaml") || name.endsWith(".toml") || name.endsWith(".sh")) {
            b.ivIcon.setImageResource(R.drawable.ic_mtrl_code);
            b.ivIcon.setColorFilter(MaterialColors.getColor(b.ivIcon, R.attr.colorSecondary));
        } else if (FileUtil.isImageFile(file.getAbsolutePath())) {
            try {
                Glide.with(b.ivIcon.getContext()).load(file).into(b.ivIcon);
            } catch (Exception ignored) {
                b.ivIcon.setImageResource(R.drawable.ic_mtrl_image);
            }
        } else {
            b.ivIcon.setImageResource(R.drawable.ic_mtrl_file);
            b.ivIcon.setColorFilter(MaterialColors.getColor(b.ivIcon, R.attr.colorOnSurfaceVariant));
        }
    }

    private static class ViewHolder {
        final ItemFileTreeBinding binding;

        ViewHolder(ItemFileTreeBinding binding) {
            this.binding = binding;
        }
    }
}
