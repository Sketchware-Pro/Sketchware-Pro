package pro.sketchware.core.ai;

import android.content.Context;

import java.util.List;

import pro.sketchware.R;

public class TerminalCliProvider implements AiChatProvider {
    @Override
    public String getId() {
        return AiAgentSettings.PROVIDER_TERMINAL_CLI;
    }

    @Override
    public String getDisplayName(Context context) {
        return context.getString(R.string.ai_agent_provider_terminal_cli);
    }

    @Override
    public boolean isConfigured(AiAgentSettings settings) {
        return settings.isTerminalReady();
    }

    @Override
    public void sendMessage(
            Context context,
            String scId,
            AiAgentSettings settings,
            List<AiChatMessage> history,
            String userMessage,
            String projectContext,
            ChatCallback callback
    ) {
        new Thread(() -> {
            String fullPrompt = history.size() <= 1
                    ? projectContext + "\nUser request:\n" + userMessage
                    : userMessage;
            String quotedPrompt = "'" + fullPrompt.replace("'", "'\"'\"'") + "'";
            String cmd = "if command -v opencode >/dev/null 2>&1; then "
                    + "opencode run " + quotedPrompt + "; "
                    + "else echo 'opencode CLI not found in PATH'; exit 127; fi";

            TerminalBridge.TerminalResult result = TerminalBridge.execute(context, scId, settings, cmd);
            if (result.isSuccess()) {
                callback.onSuccess(result.output);
            } else {
                callback.onError("Terminal CLI (exit " + result.exitCode + "):\n" + result.output);
            }
        }).start();
    }

    @Override
    public void testConnection(
            Context context,
            String scId,
            AiAgentSettings settings,
            TestCallback callback
    ) {
        new Thread(() -> {
            TerminalBridge.TerminalResult result = TerminalBridge.execute(
                    context,
                    scId,
                    settings,
                    "pwd && command -v opencode && opencode --version || echo 'Shell ready, opencode CLI not in PATH'"
            );
            callback.onResult(result.isSuccess(), result.output);
        }).start();
    }
}
