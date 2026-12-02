package pro.sketchware.core.ai;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import java.io.File;

import a.a.a.wq;

public class AiAgentSettings {
    private static final String PREFS_NAME = "ai_agent_settings";

    private static final String KEY_PROVIDER_ID = "provider_id";
    private static final String KEY_OPENCODE_CONNECT_URL = "opencode_connect_url";
    private static final String KEY_OPENCODE_BASE_URL = "opencode_base_url";
    private static final String KEY_OPENCODE_TOKEN = "opencode_token";
    private static final String KEY_OPENCODE_API_PREFIX = "opencode_api_prefix";
    private static final String KEY_OPENCODE_SESSION_PREFIX = "opencode_session_";

    private static final String KEY_ARENA_API_KEY = "arena_api_key";
    private static final String KEY_ARENA_MODEL = "arena_model";

    private static final String KEY_TERMINAL_ENABLED = "terminal_enabled";
    private static final String KEY_TERMINAL_MODE = "terminal_mode";
    private static final String KEY_SHELL_PATH = "shell_path";
    private static final String KEY_WORKSPACE_MODE = "workspace_mode";
    private static final String KEY_AUTO_EXECUTE = "auto_execute_terminal";

    public static final String PROVIDER_OPENCODE_PAIR = "opencode_pair";
    public static final String PROVIDER_ARENA_API = "arena_api";

    public static final String TERMINAL_MODE_LOCAL_SHELL = "local_shell";
    public static final String TERMINAL_MODE_TERMUX = "termux";
    public static final String TERMINAL_MODE_OPENCODE_SHELL = "opencode_shell";

    public static final String WORKSPACE_GRADLE = "gradle";
    public static final String WORKSPACE_SKETCHWARE = "sketchware";

    private final SharedPreferences prefs;

    public AiAgentSettings(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getProviderId() {
        String id = prefs.getString(KEY_PROVIDER_ID, PROVIDER_OPENCODE_PAIR);
        if (!PROVIDER_OPENCODE_PAIR.equals(id) && !PROVIDER_ARENA_API.equals(id)) {
            return PROVIDER_OPENCODE_PAIR;
        }
        return id;
    }

    public void setProviderId(String providerId) {
        prefs.edit().putString(KEY_PROVIDER_ID, providerId).apply();
    }

    public String getOpenCodeConnectUrl() {
        return prefs.getString(KEY_OPENCODE_CONNECT_URL, "").trim();
    }

    public void setOpenCodeConnectUrl(String url) {
        prefs.edit().putString(KEY_OPENCODE_CONNECT_URL, url == null ? "" : url.trim()).apply();
    }

    public String getOpenCodeBaseUrl() {
        String saved = prefs.getString(KEY_OPENCODE_BASE_URL, "").trim();
        if (!saved.isEmpty()) {
            return saved;
        }
        return extractOrigin(getOpenCodeConnectUrl());
    }

    public void setOpenCodeBaseUrl(String baseUrl) {
        prefs.edit().putString(KEY_OPENCODE_BASE_URL, normalizeBaseUrl(baseUrl)).apply();
    }

    public String getOpenCodeToken() {
        return prefs.getString(KEY_OPENCODE_TOKEN, "").trim();
    }

    public void setOpenCodeToken(String token) {
        prefs.edit().putString(KEY_OPENCODE_TOKEN, token == null ? "" : token.trim()).apply();
    }

    public String getOpenCodeApiPrefix() {
        return prefs.getString(KEY_OPENCODE_API_PREFIX, "/api");
    }

    public void setOpenCodeApiPrefix(String prefix) {
        prefs.edit().putString(KEY_OPENCODE_API_PREFIX, prefix == null ? "" : prefix).apply();
    }

    public String getOpenCodeSessionId(String scId) {
        return prefs.getString(KEY_OPENCODE_SESSION_PREFIX + scId, "");
    }

    public void setOpenCodeSessionId(String scId, String sessionId) {
        prefs.edit().putString(KEY_OPENCODE_SESSION_PREFIX + scId, sessionId == null ? "" : sessionId).apply();
    }

    public String getArenaApiKey() {
        return prefs.getString(KEY_ARENA_API_KEY, "").trim();
    }

    public void setArenaApiKey(String key) {
        prefs.edit().putString(KEY_ARENA_API_KEY, key == null ? "" : key.trim()).apply();
    }

    public String getArenaModel() {
        String model = prefs.getString(KEY_ARENA_MODEL, ArenaApiProvider.DEFAULT_MODEL).trim();
        return model.isEmpty() ? ArenaApiProvider.DEFAULT_MODEL : model;
    }

    public void setArenaModel(String model) {
        prefs.edit().putString(KEY_ARENA_MODEL, model == null ? "" : model.trim()).apply();
    }

    public boolean isTerminalEnabled() {
        return prefs.getBoolean(KEY_TERMINAL_ENABLED, true);
    }

    public void setTerminalEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_TERMINAL_ENABLED, enabled).apply();
    }

    public String getTerminalMode() {
        return prefs.getString(KEY_TERMINAL_MODE, TERMINAL_MODE_LOCAL_SHELL);
    }

    public void setTerminalMode(String mode) {
        prefs.edit().putString(KEY_TERMINAL_MODE, mode).apply();
    }

    public String getShellPath() {
        String shell = prefs.getString(KEY_SHELL_PATH, "/system/bin/sh").trim();
        return shell.isEmpty() ? "/system/bin/sh" : shell;
    }

    public void setShellPath(String shellPath) {
        prefs.edit().putString(KEY_SHELL_PATH, shellPath == null ? "/system/bin/sh" : shellPath.trim()).apply();
    }

    public String getWorkspaceMode() {
        return prefs.getString(KEY_WORKSPACE_MODE, WORKSPACE_GRADLE);
    }

    public void setWorkspaceMode(String workspaceMode) {
        prefs.edit().putString(KEY_WORKSPACE_MODE, workspaceMode).apply();
    }

    public boolean isAutoExecuteTerminal() {
        return prefs.getBoolean(KEY_AUTO_EXECUTE, false);
    }

    public void setAutoExecuteTerminal(boolean autoExecute) {
        prefs.edit().putBoolean(KEY_AUTO_EXECUTE, autoExecute).apply();
    }

    public File resolveProjectDir(String scId) {
        String path = WORKSPACE_SKETCHWARE.equals(getWorkspaceMode())
                ? wq.b(scId)
                : wq.d(scId);
        File dir = new File(path);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public boolean isTerminalReady() {
        if (!isTerminalEnabled()) return false;
        String mode = getTerminalMode();
        if (TERMINAL_MODE_LOCAL_SHELL.equals(mode)) {
            return new File(getShellPath()).exists();
        } else if (TERMINAL_MODE_OPENCODE_SHELL.equals(mode)) {
            return !getOpenCodeBaseUrl().isEmpty();
        }
        return true;
    }

    public static String extractOrigin(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) return "";
        String normalized = rawUrl.trim();
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            normalized = "http://" + normalized;
        }
        try {
            Uri uri = Uri.parse(normalized);
            if (uri.getScheme() != null && uri.getAuthority() != null) {
                return uri.getScheme() + "://" + uri.getAuthority();
            }
        } catch (Exception ignored) {
        }
        return normalizeBaseUrl(normalized);
    }

    public static String normalizeBaseUrl(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.isEmpty()) return "";
        if (!s.startsWith("http://") && !s.startsWith("https://")) {
            s = "http://" + s;
        }
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }
}
