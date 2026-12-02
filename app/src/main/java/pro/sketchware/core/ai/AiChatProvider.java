package pro.sketchware.core.ai;

import android.content.Context;

import java.util.List;

public interface AiChatProvider {
    interface ChatCallback {
        void onSuccess(String replyMarkdown);
        void onError(String errorMessage);
    }

    interface TestCallback {
        void onResult(boolean success, String statusMessage);
    }

    String getId();

    String getDisplayName(Context context);

    boolean isConfigured(AiAgentSettings settings);

    void sendMessage(
            Context context,
            String scId,
            AiAgentSettings settings,
            List<AiChatMessage> history,
            String userMessage,
            String projectContext,
            ChatCallback callback
    );

    void testConnection(
            Context context,
            String scId,
            AiAgentSettings settings,
            TestCallback callback
    );
}
