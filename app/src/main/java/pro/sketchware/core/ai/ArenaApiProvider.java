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

/**
 * Provider for the official Arena API (https://platform.arena.ai/docs/api).
 * Uses OpenAI-compatible format at https://api.arena.ai/v1 with Bearer API key
 * and default model "coding-router-preview".
 */
public class ArenaApiProvider implements AiChatProvider {
    public static final String BASE_URL = "https://api.arena.ai/v1";
    public static final String DEFAULT_MODEL = "coding-router-preview";

    private static final MediaType JSON_TYPE = MediaType.get("application/json; charset=utf-8");
    private static final Gson GSON = new Gson();

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    @Override
    public String getId() {
        return AiAgentSettings.PROVIDER_ARENA_API;
    }

    @Override
    public String getDisplayName(Context context) {
        return context.getString(R.string.ai_agent_provider_arena_api);
    }

    @Override
    public boolean isConfigured(AiAgentSettings settings) {
        return !settings.getArenaApiKey().isEmpty();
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
                String apiKey = settings.getArenaApiKey();
                if (apiKey.isEmpty()) {
                    callback.onError("Please enter your Arena API Key in Ai Agent Settings.");
                    return;
                }

                JsonArray messages = new JsonArray();
                JsonObject sysMsg = new JsonObject();
                sysMsg.addProperty("role", "system");
                sysMsg.addProperty("content", projectContext);
                messages.add(sysMsg);

                int startIdx = Math.max(0, history.size() - 14);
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

                if (history.isEmpty() || !userMessage.equals(history.get(history.size() - 1).content)) {
                    JsonObject curMsg = new JsonObject();
                    curMsg.addProperty("role", "user");
                    curMsg.addProperty("content", userMessage);
                    messages.add(curMsg);
                }

                JsonObject payload = new JsonObject();
                payload.addProperty("model", settings.getArenaModel());
                payload.add("messages", messages);

                Request req = new Request.Builder()
                        .url(BASE_URL + "/chat/completions")
                        .post(RequestBody.create(GSON.toJson(payload), JSON_TYPE))
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Authorization", "Bearer " + apiKey)
                        .build();

                try (Response resp = client.newCall(req).execute()) {
                    String body = resp.body() != null ? resp.body().string() : "";
                    if (!resp.isSuccessful()) {
                        callback.onError("Arena API HTTP " + resp.code() + ": " + body);
                        return;
                    }
                    JsonObject obj = GSON.fromJson(body, JsonObject.class);
                    if (obj == null || !obj.has("choices") || obj.getAsJsonArray("choices").isEmpty()) {
                        callback.onError("Unexpected Arena API response: " + body);
                        return;
                    }
                    String reply = obj.getAsJsonArray("choices")
                            .get(0).getAsJsonObject()
                            .getAsJsonObject("message")
                            .get("content").getAsString();
                    callback.onSuccess(reply);
                }
            } catch (Exception e) {
                callback.onError("Arena API error: " + e.getMessage());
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
                String apiKey = settings.getArenaApiKey();
                if (apiKey.isEmpty()) {
                    callback.onResult(false, "Arena API Key is required.");
                    return;
                }
                Request req = new Request.Builder()
                        .url(BASE_URL + "/models")
                        .get()
                        .addHeader("Authorization", "Bearer " + apiKey)
                        .build();
                try (Response resp = client.newCall(req).execute()) {
                    String body = resp.body() != null ? resp.body().string() : "";
                    if (resp.isSuccessful()) {
                        callback.onResult(true, "Connected to Arena API (" + BASE_URL + ") · Model: " + settings.getArenaModel());
                    } else {
                        callback.onResult(false, "Arena API HTTP " + resp.code() + ": " + body);
                    }
                }
            } catch (Exception e) {
                callback.onResult(false, "Arena API connection failed: " + e.getMessage());
            }
        }).start();
    }
}
