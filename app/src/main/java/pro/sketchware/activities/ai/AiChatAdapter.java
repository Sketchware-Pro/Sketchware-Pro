package pro.sketchware.activities.ai;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;

import io.noties.markwon.Markwon;
import pro.sketchware.R;
import pro.sketchware.core.ai.AiChatMessage;
import pro.sketchware.core.ai.TerminalBridge;
import pro.sketchware.databinding.ItemAiChatMessageBinding;
import pro.sketchware.utility.SketchwareUtil;

public class AiChatAdapter extends RecyclerView.Adapter<AiChatAdapter.ViewHolder> {
    public interface OnMessageActionListener {
        void onRunCommand(String command);
        void onApplyFileEdit(TerminalBridge.FileEditPatch patch);
    }

    private final List<AiChatMessage> messages = new ArrayList<>();
    private final Markwon markwon;
    private final OnMessageActionListener actionListener;

    public AiChatAdapter(Context context, OnMessageActionListener actionListener) {
        this.markwon = Markwon.create(context);
        this.actionListener = actionListener;
    }

    public void setMessages(List<AiChatMessage> list) {
        messages.clear();
        messages.addAll(list);
        notifyDataSetChanged();
    }

    public void addMessage(AiChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAiChatMessageBinding binding = ItemAiChatMessageBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AiChatMessage msg = messages.get(position);
        ItemAiChatMessageBinding b = holder.binding;
        Context ctx = b.getRoot().getContext();

        b.actionsContainer.removeAllViews();
        b.actionsContainer.setVisibility(View.GONE);

        LinearLayout.LayoutParams cardParams = (LinearLayout.LayoutParams) b.cardMessage.getLayoutParams();
        int maxWidth = (int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.86f);
        b.tvMessageContent.setMaxWidth(maxWidth);

        if (msg.role == AiChatMessage.Role.USER) {
            cardParams.gravity = Gravity.END;
            b.cardMessage.setCardBackgroundColor(MaterialColors.getColor(b.cardMessage, R.attr.colorPrimaryContainer));
            b.tvRoleLabel.setText("You");
            b.tvRoleLabel.setTextColor(MaterialColors.getColor(b.tvRoleLabel, R.attr.colorOnPrimaryContainer));
            b.tvMessageContent.setTextColor(MaterialColors.getColor(b.tvMessageContent, R.attr.colorOnPrimaryContainer));
            b.tvMessageContent.setTypeface(Typeface.DEFAULT);
            b.tvMessageContent.setText(msg.content);
        } else if (msg.role == AiChatMessage.Role.TERMINAL) {
            cardParams.gravity = Gravity.START;
            b.cardMessage.setCardBackgroundColor(MaterialColors.getColor(b.cardMessage, R.attr.colorSurfaceContainerHighest));
            String header = "Terminal · exit " + msg.exitCode;
            b.tvRoleLabel.setText(header);
            b.tvRoleLabel.setTextColor(MaterialColors.getColor(b.tvRoleLabel,
                    msg.exitCode == 0 ? R.attr.colorPrimary : R.attr.colorError));
            b.tvMessageContent.setTextColor(MaterialColors.getColor(b.tvMessageContent, R.attr.colorOnSurface));
            b.tvMessageContent.setTypeface(Typeface.MONOSPACE);
            String display = (msg.command != null && !msg.command.isEmpty() ? "$ " + msg.command + "\n" : "")
                    + (msg.content != null ? msg.content : "");
            b.tvMessageContent.setText(display);
        } else if (msg.role == AiChatMessage.Role.SYSTEM) {
            cardParams.gravity = Gravity.CENTER_HORIZONTAL;
            b.cardMessage.setCardBackgroundColor(MaterialColors.getColor(b.cardMessage, R.attr.colorSurfaceContainerHigh));
            b.tvRoleLabel.setText(msg.providerLabel != null ? msg.providerLabel : "System");
            b.tvRoleLabel.setTextColor(MaterialColors.getColor(b.tvRoleLabel, R.attr.colorSecondary));
            b.tvMessageContent.setTextColor(MaterialColors.getColor(b.tvMessageContent, R.attr.colorOnSurfaceVariant));
            b.tvMessageContent.setTypeface(Typeface.DEFAULT);
            markwon.setMarkdown(b.tvMessageContent, msg.content != null ? msg.content : "");
        } else {
            cardParams.gravity = Gravity.START;
            b.cardMessage.setCardBackgroundColor(MaterialColors.getColor(b.cardMessage, R.attr.colorSurfaceContainer));
            b.tvRoleLabel.setText(msg.providerLabel != null ? msg.providerLabel : "Ai Agent");
            b.tvRoleLabel.setTextColor(MaterialColors.getColor(b.tvRoleLabel, R.attr.colorPrimary));
            b.tvMessageContent.setTextColor(MaterialColors.getColor(b.tvMessageContent, R.attr.colorOnSurface));
            b.tvMessageContent.setTypeface(Typeface.DEFAULT);
            markwon.setMarkdown(b.tvMessageContent, msg.content != null ? msg.content : "");

            List<String> commands = TerminalBridge.extractShellCommands(msg.content);
            List<TerminalBridge.FileEditPatch> patches = TerminalBridge.extractFileEdits(msg.content);

            if (!commands.isEmpty() || !patches.isEmpty()) {
                b.actionsContainer.setVisibility(View.VISIBLE);
                for (String cmd : commands) {
                    MaterialButton btn = new MaterialButton(
                            ctx,
                            null,
                            com.google.android.material.R.attr.materialButtonTonalStyle
                    );
                    btn.setText(ctx.getString(R.string.ai_agent_run_in_terminal) + ": " + previewOneLine(cmd));
                    btn.setAllCaps(false);
                    btn.setTextSize(12f);
                    btn.setIconResource(R.drawable.ic_mtrl_terminal);
                    btn.setIconSize(SketchwareUtil.dpToPx(16));
                    btn.setOnClickListener(v -> {
                        if (actionListener != null) actionListener.onRunCommand(cmd);
                    });
                    b.actionsContainer.addView(btn);
                }
                for (TerminalBridge.FileEditPatch patch : patches) {
                    MaterialButton btn = new MaterialButton(
                            ctx,
                            null,
                            com.google.android.material.R.attr.materialButtonOutlinedStyle
                    );
                    btn.setText(ctx.getString(R.string.ai_agent_apply_file_edit) + ": " + patch.relativePath);
                    btn.setAllCaps(false);
                    btn.setTextSize(12f);
                    btn.setIconResource(R.drawable.ic_mtrl_edit);
                    btn.setIconSize(SketchwareUtil.dpToPx(16));
                    btn.setOnClickListener(v -> {
                        if (actionListener != null) actionListener.onApplyFileEdit(patch);
                    });
                    b.actionsContainer.addView(btn);
                }
            }
        }
        b.cardMessage.setLayoutParams(cardParams);
    }

    private String previewOneLine(String cmd) {
        String single = cmd.replace('\n', ' ').trim();
        return single.length() > 32 ? single.substring(0, 32) + "…" : single;
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemAiChatMessageBinding binding;

        ViewHolder(ItemAiChatMessageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
