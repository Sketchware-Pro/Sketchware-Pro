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

    public interface ConnectCallback {
        void onConnected(String sessionId, String statusMessage);
        void onError(String errorMessage);
    }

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
        return !settings.getOpenCodeBaseUrl().isEmpty() || !settings.getOpenCodeConnectUrl().isEmpty();
    }

    /**
     * Redeems an OpenCode connect link (e.g. http://127.0.0.1:49374/auth/connect/<code >),
     * detects the API surface (/api for OpenCode v2 or root for v1), and immediately creates
     * a fresh session scoped to the active project.
     */
    public void connectAndStartFreshSession(
            Context context,
            String scId,
            AiAgentSettings settings,
            String rawLink,
            ConnectCallback callback
    ) {
        new Thread(() -> {
            try {
                String normalized = AiAgentSettings.normalizeBaseUrl(rawLink);
                if (normalized.isEmpty()) {
                    callback.onError("Please enter the OpenCode connection link.");
                    return;
                }

                settings.setOpenCodeConnectUrl(normalized);
                String origin = AiAgentSettings.extractOrigin(normalized);
                settings.setOpenCodeBaseUrl(origin);

                File projectDir = settings.resolveProjectDir(scId);

                if (normalized.contains("/auth/connect/")) {
                    redeemConnectLink(client, normalized, settings, projectDir);
                }

                String prefix = detectApiPrefix(client, origin, settings, projectDir);
                settings.setOpenCodeApiPrefix(prefix);

                // Always create a fresh session right after connecting
                settings.setOpenCodeSessionId(scId, "");
                String sessionId = createSession(client, origin, prefix, scId, settings, projectDir);
                settings.setOpenCodeSessionId(scId, sessionId);

                callback.onConnected(
                        sessionId,
                        "Connected to " + origin + " (" + (prefix.isEmpty() ? "v1" : "v2") + ")\nNew session ready: " + sessionId
                );
            } catch (Exception e) {
                callback.onError("Connection failed: " + e.getMessage());
            }
        }).start();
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
                String baseUrl = settings.getOpenCodeBaseUrl();
                if (baseUrl.isEmpty()) {
                    callback.onError("Please paste your OpenCode connect link first.");
                    return;
                }

                File projectDir = settings.resolveProjectDir(scId);

                // If the user saved a /auth/connect/ URL without tapping Connect first, redeem it once now
                String connectUrl = settings.getOpenCodeConnectUrl();
                if (settings.getOpenCodeToken().isEmpty() && connectUrl.contains("/auth/connect/")) {
                    redeemConnectLink(client, connectUrl, settings, projectDir);
                    String detected = detectApiPrefix(client, baseUrl, settings, projectDir);
                    settings.setOpenCodeApiPrefix(detected);
                }

                String prefix = settings.getOpenCodeApiPrefix();
                String sessionId = ensureSession(client, baseUrl, prefix, scId, settings, projectDir);

                String reply = postMessage(baseUrl, prefix, sessionId, settings, projectDir, userMessage, projectContext, history.size() <= 1);
                if (reply == null) {
                    // Session missing/expired on server; create a fresh one automatically
                    settings.setOpenCodeSessionId(scId, "");
                    sessionId = createSession(client, baseUrl, prefix, scId, settings, projectDir);
                    settings.setOpenCodeSessionId(scId, sessionId);
                    reply = postMessage(baseUrl, prefix, sessionId, settings, projectDir, userMessage, projectContext, true);
                }
                callback.onSuccess(reply != null ? reply : "(empty response from OpenCode)");
            } catch (Exception e) {
                callback.onError("OpenCode error: " + e.getMessage());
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
        String link = !settings.getOpenCodeConnectUrl().isEmpty()
                ? settings.getOpenCodeConnectUrl()
                : settings.getOpenCodeBaseUrl();
        connectAndStartFreshSession(context, scId, settings, link, new ConnectCallback() {
            @Override
            public void onConnected(String sessionId, String statusMessage) {
                callback.onResult(true, statusMessage);
            }

            @Override
            public void onError(String errorMessage) {
                callback.onResult(false, errorMessage);
            }
        });
    }

    private static void redeemConnectLink(
            OkHttpClient client,
            String connectUrl,
            AiAgentSettings settings,
            File projectDir
    ) throws IOException {
        Request req = new Request.Builder()
                .url(connectUrl)
                .get()
                .addHeader("Accept", "application/json")
                .addHeader("x-opencode-directory", projectDir.getAbsolutePath())
                .build();

        try (Response resp = client.newCall(req).execute()) {
            String body = resp.body() != null ? resp.body().string() : "";
            if (!resp.isSuccessful()) {
                throw new IOException("Connect link failed (HTTP " + resp.code() + "): " + body);
            }
            JsonObject obj = GSON.fromJson(body, JsonObject.class);
            String token = "";
            if (obj != null) {
                if (obj.has("token") && obj.get("token").isJsonPrimitive()) {
                    token = obj.get("token").getAsString();
                } else if (obj.has("sessionToken") && obj.get("sessionToken").isJsonPrimitive()) {
                    token = obj.get("sessionToken").getAsString();
                } else if (obj.has("password") && obj.get("password").isJsonPrimitive()) {
                    token = obj.get("password").getAsString();
                } else if (obj.has("access_token") && obj.get("access_token").isJsonPrimitive()) {
                    token = obj.get("access_token").getAsString();
                }
            }
            if (token.isEmpty()) {
                throw new IOException("No token returned from /auth/connect endpoint: " + body);
            }
            settings.setOpenCodeToken(token);
            // Clear the single-use connect path from connectUrl? Keep origin only so retries never re-redeem an expired code.
            settings.setOpenCodeConnectUrl(settings.getOpenCodeBaseUrl());
        }
    }

    static String detectApiPrefix(
            OkHttpClient client,
            String baseUrl,
            AiAgentSettings settings,
            File projectDir
    ) {
        // OpenCode v2 exposes /api/info and /api/health returning JSON; v1 returns HTML for SPA routes
        String[] v2Probes = {"/api/info", "/api/health", "/api/session"};
        for (String path : v2Probes) {
            if (isJsonSuccess(client, baseUrl + path, settings, projectDir)) {
                return "/api";
            }
        }
        String[] v1Probes = {"/global/health", "/session"};
        for (String path : v1Probes) {
            if (isJsonSuccess(client, baseUrl + path, settings, projectDir)) {
                return "";
            }
        }
        return "/api";
    }

    private static boolean isJsonSuccess(
            OkHttpClient client,
            String url,
            AiAgentSettings settings,
            File projectDir
    ) {
        Request.Builder builder = new Request.Builder()
                .url(url)
                .get()
                .addHeader("Accept", "application/json")
                .addHeader("x-opencode-directory", projectDir.getAbsolutePath());
        try (Response resp = executeWithAuth(client, builder, settings)) {
            if (!resp.isSuccessful()) return false;
            String contentType = resp.header("Content-Type", "");
            if (contentType != null && contentType.toLowerCase().contains("text/html")) {
                return false;
            }
            String body = resp.body() != null ? resp.body().string().trim() : "";
            return body.startsWith("{") || body.startsWith("[");
        } catch (Exception ignored) {
            return false;
        }
    }

    static Response executeWithAuth(OkHttpClient client, Request.Builder baseBuilder, AiAgentSettings settings) throws IOException {
        String token = settings.getOpenCodeToken();
        if (token.isEmpty()) {
            return client.newCall(baseBuilder.build()).execute();
        }

        String basicHeader;
        if (token.contains(":") && !token.startsWith("Bearer ")) {
            String[] parts = token.split(":", 2);
            basicHeader = Credentials.basic(parts[0], parts[1]);
        } else {
            basicHeader = Credentials.basic("opencode", token);
        }

        Request basicReq = baseBuilder.build().newBuilder()
                .header("Authorization", basicHeader)
                .header("Accept", "application/json")
                .build();
        Response resp = client.newCall(basicReq).execute();
        if (resp.code() != 401) {
            return resp;
        }
        resp.close();

        String bearer = token.startsWith("Bearer ") ? token : "Bearer " + token;
        Request bearerReq = baseBuilder.build().newBuilder()
                .header("Authorization", bearer)
                .header("Accept", "application/json")
                .build();
        return client.newCall(bearerReq).execute();
    }

    static String ensureSession(
            OkHttpClient client,
            String baseUrl,
            String apiPrefix,
            String scId,
            AiAgentSettings settings,
            File projectDir
    ) throws IOException {
        String existing = settings.getOpenCodeSessionId(scId);
        if (!existing.isEmpty()) {
            return existing;
        }
        String created = createSession(client, baseUrl, apiPrefix, scId, settings, projectDir);
        settings.setOpenCodeSessionId(scId, created);
        return created;
    }

    static String createSession(
            OkHttpClient client,
            String baseUrl,
            String apiPrefix,
            String scId,
            AiAgentSettings settings,
            File projectDir
    ) throws IOException {
        JsonObject payload = new JsonObject();
        payload.addProperty("title", "Sketchware Project " + scId);

        Request.Builder builder = new Request.Builder()
                .url(baseUrl + apiPrefix + "/session")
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
            return obj.get("id").getAsString();
        }
    }

    private String postMessage(
            String baseUrl,
            String apiPrefix,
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

        Request.Builder builder = new Request.Builder()
                .url(baseUrl + apiPrefix + "/session/" + sessionId + "/message")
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
