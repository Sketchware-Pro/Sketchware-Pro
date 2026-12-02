package pro.sketchware.core.ai;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import pro.sketchware.R;

public class OpenAiCompatibleProvider implements AiChatProvider {
    private static final MediaType JSON_TYPE = MediaType.get("application/json; charset=utf-8");
    private static final Gson GSON = new Gson();

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build();

    @Override
    public String getId() {
        return AiAgentSettings.PROVIDER_OPENAI_COMPATIBLE;
    }

    @Override
    public String getDisplayName(Context context) {
        return context.getString(R.string.ai_agent_provider_openai_compatible);
    }

    @Override
    public boolean isConfigured(AiAgentSettings settings) {
        return !settings.getCustomApiUrl().isEmpty() && !settings.getCustomApiKey().isEmpty();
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
            try {
                if (!isConfigured(settings)) {
                    callback.onError("Please configure API Base URL and API Key in Ai Agent Settings.");
                    return;
                }

                JsonArray messages = new JsonArray();
                JsonObject sysMsg = new JsonObject();
                sysMsg.addProperty("role", "system");
                sysMsg.addProperty("content", projectContext);
                messages.add(sysMsg);

                int startIdx = Math.max(0, history.size() - 12);
                for (int i = startIdx; i < history.size(); i++) {
                    AiChatMessage m = history.get(i);
                    if (m.role == AiChatMessage.Role.SYSTEM) continue;
                    JsonObject msgObj = new JsonObject();
                    if (m.role == AiChatMessage.Role.USER) {
                        msgObj.addProperty("role", "user");
                        msgObj.addProperty("content", m.content);
                    } else if (m.role == AiChatMessage.Role.ASSISTANT) {
                        msgObj.addProperty("role", "assistant");
                        msgObj.addProperty("content", m.content);
                    } else if (m.role == AiChatMessage.Role.TERMINAL) {
                        msgObj.addProperty("role", "user");
                        msgObj.addProperty("content", "[Terminal output for `" + m.command + "` (exit " + m.exitCode + ")]:\n" + m.content);
                    }
                    messages.add(msgObj);
                }

                // Append current userMessage if not already last item
                if (history.isEmpty() || !userMessage.equals(history.get(history.size() - 1).content)) {
                    JsonObject curMsg = new JsonObject();
                    curMsg.addProperty("role", "user");
                    curMsg.addProperty("content", userMessage);
                    messages.add(curMsg);
                }

                JsonObject payload = new JsonObject();
                payload.addProperty("model", settings.getCustomApiModel());
                payload.add("messages", messages);

                Request req = new Request.Builder()
                        .url(settings.getCustomApiUrl() + "/chat/completions")
                        .post(RequestBody.create(GSON.toJson(payload), JSON_TYPE))
                        .addHeader("Authorization", "Bearer " + settings.getCustomApiKey())
                        .build();

                try (Response resp = client.newCall(req).execute()) {
                    String body = resp.body() != null ? resp.body().string() : "";
                    if (!resp.isSuccessful()) {
                        callback.onError("API HTTP " + resp.code() + ": " + body);
                        return;
                    }
                    JsonObject obj = GSON.fromJson(body, JsonObject.class);
                    String reply = obj.getAsJsonArray("choices")
                            .get(0).getAsJsonObject()
                            .getAsJsonObject("message")
                            .get("content").getAsString();
                    callback.onSuccess(reply);
                }
            } catch (Exception e) {
                callback.onError("API error: " + e.getMessage());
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
            try {
                if (!isConfigured(settings)) {
                    callback.onResult(false, "API Base URL and API Key are required.");
                    return;
                }
                Request req = new Request.Builder()
                        .url(settings.getCustomApiUrl() + "/models")
                        .get()
                        .addHeader("Authorization", "Bearer " + settings.getCustomApiKey())
                        .build();
                try (Response resp = client.newCall(req).execute()) {
                    callback.onResult(resp.isSuccessful(), "HTTP " + resp.code() + " (" + settings.getCustomApiUrl() + ")");
                }
            } catch (Exception e) {
                callback.onResult(false, "API connection failed: " + e.getMessage());
            }
        }).start();
    }
}
