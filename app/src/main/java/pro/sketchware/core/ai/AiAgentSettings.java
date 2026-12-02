package pro.sketchware.core.ai;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;

import a.a.a.wq;

public class AiAgentSettings {
    private static final String PREFS_NAME = "ai_agent_settings";

    private static final String KEY_PROVIDER_ID = "provider_id";
    private static final String KEY_OPENCODE_URL = "opencode_url";
    private static final String KEY_OPENCODE_PAIR_CODE = "opencode_pair_code";
    private static final String KEY_OPENCODE_MODEL = "opencode_model";
    private static final String KEY_OPENCODE_SESSION_PREFIX = "opencode_session_";

    private static final String KEY_TERMINAL_ENABLED = "terminal_enabled";
    private static final String KEY_TERMINAL_MODE = "terminal_mode";
    private static final String KEY_SHELL_PATH = "shell_path";
    private static final String KEY_WORKSPACE_MODE = "workspace_mode";
    private static final String KEY_AUTO_EXECUTE = "auto_execute_terminal";

    private static final String KEY_CUSTOM_API_URL = "custom_api_url";
    private static final String KEY_CUSTOM_API_KEY = "custom_api_key";
    private static final String KEY_CUSTOM_API_MODEL = "custom_api_model";

    public static final String PROVIDER_OPENCODE_PAIR = "opencode_pair";
    public static final String PROVIDER_TERMINAL_CLI = "terminal_cli";
    public static final String PROVIDER_OPENAI_COMPATIBLE = "openai_compatible";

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
        return prefs.getString(KEY_PROVIDER_ID, PROVIDER_OPENCODE_PAIR);
    }

    public void setProviderId(String providerId) {
        prefs.edit().putString(KEY_PROVIDER_ID, providerId).apply();
    }

    public String getOpenCodeUrl() {
        String raw = prefs.getString(KEY_OPENCODE_URL, "http://127.0.0.1:4096").trim();
        if (raw.isEmpty()) return "http://127.0.0.1:4096";
        if (!raw.startsWith("http://") && !raw.startsWith("https://")) {
            raw = "http://" + raw;
        }
        while (raw.endsWith("/")) {
            raw = raw.substring(0, raw.length() - 1);
        }
        return raw;
    }

    public void setOpenCodeUrl(String url) {
        prefs.edit().putString(KEY_OPENCODE_URL, url == null ? "" : url.trim()).apply();
    }

    public String getOpenCodePairCode() {
        return prefs.getString(KEY_OPENCODE_PAIR_CODE, "").trim();
    }

    public void setOpenCodePairCode(String code) {
        prefs.edit().putString(KEY_OPENCODE_PAIR_CODE, code == null ? "" : code.trim()).apply();
    }

    public String getOpenCodeModel() {
        return prefs.getString(KEY_OPENCODE_MODEL, "").trim();
    }

    public void setOpenCodeModel(String model) {
        prefs.edit().putString(KEY_OPENCODE_MODEL, model == null ? "" : model.trim()).apply();
    }

    public String getOpenCodeSessionId(String scId) {
        return prefs.getString(KEY_OPENCODE_SESSION_PREFIX + scId, "");
    }

    public void setOpenCodeSessionId(String scId, String sessionId) {
        prefs.edit().putString(KEY_OPENCODE_SESSION_PREFIX + scId, sessionId == null ? "" : sessionId).apply();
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

    public String getCustomApiUrl() {
        String raw = prefs.getString(KEY_CUSTOM_API_URL, "https://api.openai.com/v1").trim();
        while (raw.endsWith("/")) {
            raw = raw.substring(0, raw.length() - 1);
        }
        return raw;
    }

    public void setCustomApiUrl(String url) {
        prefs.edit().putString(KEY_CUSTOM_API_URL, url == null ? "" : url.trim()).apply();
    }

    public String getCustomApiKey() {
        return prefs.getString(KEY_CUSTOM_API_KEY, "").trim();
    }

    public void setCustomApiKey(String key) {
        prefs.edit().putString(KEY_CUSTOM_API_KEY, key == null ? "" : key.trim()).apply();
    }

    public String getCustomApiModel() {
        String model = prefs.getString(KEY_CUSTOM_API_MODEL, "gpt-4o-mini").trim();
        return model.isEmpty() ? "gpt-4o-mini" : model;
    }

    public void setCustomApiModel(String model) {
        prefs.edit().putString(KEY_CUSTOM_API_MODEL, model == null ? "" : model.trim()).apply();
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
            return !getOpenCodeUrl().isEmpty();
        }
        return true;
    }
}
