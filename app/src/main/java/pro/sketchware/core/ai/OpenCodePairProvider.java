package pro.sketchware.core.ai;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Credentials;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import pro.sketchware.R;

public class OpenCodePairProvider implements AiChatProvider {
    private static final MediaType JSON_TYPE = MediaType.get("application/json; charset=utf-8");
    private static final Gson GSON = new Gson();

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    @Override
    public String getId() {
        return AiAgentSettings.PROVIDER_OPENCODE_PAIR;
    }

    @Override
    public String getDisplayName(Context context) {
        return context.getString(R.string.ai_agent_provider_opencode_pair);
    }

    @Override
    public boolean isConfigured(AiAgentSettings settings) {
        return !settings.getOpenCodeUrl().isEmpty();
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
                String baseUrl = settings.getOpenCodeUrl();
                File projectDir = settings.resolveProjectDir(scId);
                String pairCode = settings.getOpenCodePairCode();
                if (!pairCode.isEmpty()) {
                    tryPairIfSupported(client, baseUrl, pairCode, projectDir);
                }

                String sessionId = ensureSession(client, baseUrl, scId, settings, projectDir);
                String reply = postMessage(baseUrl, sessionId, settings, projectDir, userMessage, projectContext, history.size() <= 1);
                if (reply == null) {
                    // Session might have been reset on the OpenCode server; recreate once.
                    settings.setOpenCodeSessionId(scId, "");
                    sessionId = ensureSession(client, baseUrl, scId, settings, projectDir);
                    reply = postMessage(baseUrl, sessionId, settings, projectDir, userMessage, projectContext, true);
                }
                callback.onSuccess(reply != null ? reply : "(empty response from opencode pair)");
            } catch (Exception e) {
                callback.onError("OpenCode Pair error: " + e.getMessage());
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
                String baseUrl = settings.getOpenCodeUrl();
                File projectDir = settings.resolveProjectDir(scId);
                String pairCode = settings.getOpenCodePairCode();
                String pairNote = "";
                if (!pairCode.isEmpty()) {
                    pairNote = tryPairIfSupported(client, baseUrl, pairCode, projectDir);
                }

                Request.Builder healthReq = new Request.Builder()
                        .url(baseUrl + "/global/health")
                        .get()
                        .addHeader("x-opencode-directory", projectDir.getAbsolutePath());

                try (Response resp = executeWithAuth(client, healthReq, settings)) {
                    if (resp.isSuccessful()) {
                        String body = resp.body() != null ? resp.body().string() : "";
                        callback.onResult(true, "Connected to OpenCode (" + baseUrl + ")"
                                + (pairNote.isEmpty() ? "" : "\n" + pairNote)
                                + (body.isEmpty() ? "" : "\n" + body));
                        return;
                    }
                }

                // Fallback probe to /session for servers without /global/health
                Request.Builder sessReq = new Request.Builder()
                        .url(baseUrl + "/session")
                        .get()
                        .addHeader("x-opencode-directory", projectDir.getAbsolutePath());

                try (Response resp = executeWithAuth(client, sessReq, settings)) {
                    if (resp.isSuccessful()) {
                        callback.onResult(true, "Connected to OpenCode (" + baseUrl + ")");
                    } else {
                        callback.onResult(false, "HTTP " + resp.code() + " from " + baseUrl);
                    }
                }
            } catch (Exception e) {
                callback.onResult(false, "Connection failed: " + e.getMessage()
                        + "\nTip: Run 'opencode pair --port 4096' or 'opencode serve --port 4096' in Terminal/Termux.");
            }
        }).start();
    }

    static Response executeWithAuth(OkHttpClient client, Request.Builder baseBuilder, AiAgentSettings settings) throws IOException {
        String code = settings.getOpenCodePairCode();
        if (code.isEmpty()) {
            return client.newCall(baseBuilder.build()).execute();
        }

        String basicHeader;
        if (code.contains(":") && !code.startsWith("Bearer ")) {
            String[] parts = code.split(":", 2);
            basicHeader = Credentials.basic(parts[0], parts[1]);
        } else {
            basicHeader = Credentials.basic("opencode", code);
        }

        // First try HTTP Basic Auth (used by `opencode serve` server password)
        Request basicReq = baseBuilder.build().newBuilder()
                .header("Authorization", basicHeader)
                .header("X-OpenCode-Pair-Code", code)
                .build();
        Response resp = client.newCall(basicReq).execute();
        if (resp.code() != 401) {
            return resp;
        }
        resp.close();

        // Fallback to Bearer token (used by `opencode pair` / proxy tokens)
        String bearer = code.startsWith("Bearer ") ? code : "Bearer " + code;
        Request bearerReq = baseBuilder.build().newBuilder()
                .header("Authorization", bearer)
                .header("X-OpenCode-Pair-Code", code)
                .build();
        return client.newCall(bearerReq).execute();
    }

    private static String tryPairIfSupported(OkHttpClient client, String baseUrl, String pairCode, File projectDir) {
        try {
            JsonObject payload = new JsonObject();
            payload.addProperty("code", pairCode);
            payload.addProperty("token", pairCode);
            Request req = new Request.Builder()
                    .url(baseUrl + "/pair")
                    .post(RequestBody.create(GSON.toJson(payload), JSON_TYPE))
                    .addHeader("x-opencode-directory", projectDir.getAbsolutePath())
                    .addHeader("Authorization", "Bearer " + pairCode)
                    .addHeader("X-OpenCode-Pair-Code", pairCode)
                    .build();
            try (Response resp = client.newCall(req).execute()) {
                if (resp.isSuccessful()) {
                    return "Paired with code.";
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    static String ensureSession(
            OkHttpClient client,
            String baseUrl,
            String scId,
            AiAgentSettings settings,
            File projectDir
    ) throws IOException {
        String existing = settings.getOpenCodeSessionId(scId);
        if (!existing.isEmpty()) {
            return existing;
        }
        JsonObject payload = new JsonObject();
        payload.addProperty("title", "Sketchware Project " + scId);

        Request.Builder builder = new Request.Builder()
                .url(baseUrl + "/session")
                .post(RequestBody.create(GSON.toJson(payload), JSON_TYPE))
                .addHeader("x-opencode-directory", projectDir.getAbsolutePath());

        try (Response resp = executeWithAuth(client, builder, settings)) {
            String body = resp.body() != null ? resp.body().string() : "";
            if (!resp.isSuccessful()) {
                throw new IOException("Create session HTTP " + resp.code() + ": " + body);
            }
            JsonObject obj = GSON.fromJson(body, JsonObject.class);
            if (obj == null || !obj.has("id")) {
                throw new IOException("Invalid session response: " + body);
            }
            String id = obj.get("id").getAsString();
            settings.setOpenCodeSessionId(scId, id);
            return id;
        }
    }

    private String postMessage(
            String baseUrl,
            String sessionId,
            AiAgentSettings settings,
            File projectDir,
            String userMessage,
            String projectContext,
            boolean includeContext
    ) throws IOException {
        JsonObject payload = new JsonObject();
        JsonArray parts = new JsonArray();
        JsonObject textPart = new JsonObject();
        textPart.addProperty("type", "text");

        String text = includeContext
                ? projectContext + "\nUser request:\n" + userMessage
                : userMessage;
        textPart.addProperty("text", text);
        parts.add(textPart);
        payload.add("parts", parts);

        String modelSpec = settings.getOpenCodeModel();
        if (!modelSpec.isEmpty()) {
            String[] split = modelSpec.split("/", 2);
            if (split.length == 2) {
                JsonObject modelObj = new JsonObject();
                modelObj.addProperty("providerID", split[0].trim());
                modelObj.addProperty("modelID", split[1].trim());
                payload.add("model", modelObj);
            }
        }

        Request.Builder builder = new Request.Builder()
                .url(baseUrl + "/session/" + sessionId + "/message")
                .post(RequestBody.create(GSON.toJson(payload), JSON_TYPE))
                .addHeader("x-opencode-directory", projectDir.getAbsolutePath());

        try (Response resp = executeWithAuth(client, builder, settings)) {
            if (resp.code() == 404) {
                return null;
            }
            String body = resp.body() != null ? resp.body().string() : "";
            if (!resp.isSuccessful()) {
                throw new IOException("Message HTTP " + resp.code() + ": " + body);
            }
            String parsed = TerminalBridge.parseOpenCodeText(body);
            if (!parsed.isEmpty()) {
                return parsed;
            }
            // Fallback check for { info, parts } or array
            JsonElement el = GSON.fromJson(body, JsonElement.class);
            if (el != null && el.isJsonObject()) {
                JsonObject obj = el.getAsJsonObject();
                if (obj.has("message")) {
                    return TerminalBridge.parseOpenCodeText(obj.get("message").toString());
                }
            }
            return body;
        }
    }
}
