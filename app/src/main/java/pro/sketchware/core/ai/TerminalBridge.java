package pro.sketchware.core.ai;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import pro.sketchware.utility.FileUtil;

public final class TerminalBridge {
    private static final int COMMAND_TIMEOUT_SECONDS = 45;
    private static final int MAX_OUTPUT_CHARS = 16000;
    private static final MediaType JSON_TYPE = MediaType.get("application/json; charset=utf-8");
    private static final Gson GSON = new Gson();

    private static final Pattern CODE_FENCE_PATTERN = Pattern.compile(
            "```([a-zA-Z0-9_.:/-]*)\\s*\\n([\\s\\S]*?)\\n```",
            Pattern.MULTILINE
    );

    private TerminalBridge() {
    }

    public static class TerminalResult {
        public final int exitCode;
        public final String output;
        public final String modeUsed;

        public TerminalResult(int exitCode, String output, String modeUsed) {
            this.exitCode = exitCode;
            this.output = output == null ? "" : output;
            this.modeUsed = modeUsed;
        }

        public boolean isSuccess() {
            return exitCode == 0;
        }
    }

    public static class FileEditPatch {
        public final String relativePath;
        public final String content;

        public FileEditPatch(String relativePath, String content) {
            this.relativePath = relativePath;
            this.content = content;
        }
    }

    public static TerminalResult execute(
            Context context,
            String scId,
            AiAgentSettings settings,
            String command
    ) {
        if (!settings.isTerminalEnabled()) {
            return new TerminalResult(1, "Terminal integration is disabled in Settings.", settings.getTerminalMode());
        }
        if (command == null || command.trim().isEmpty()) {
            return new TerminalResult(1, "Empty command.", settings.getTerminalMode());
        }

        File workingDir = settings.resolveProjectDir(scId);
        String mode = settings.getTerminalMode();

        if (AiAgentSettings.TERMINAL_MODE_TERMUX.equals(mode)) {
            return executeViaTermux(context, workingDir, command);
        } else if (AiAgentSettings.TERMINAL_MODE_OPENCODE_SHELL.equals(mode)) {
            return executeViaOpenCodeServer(scId, settings, workingDir, command);
        } else {
            return executeLocalShell(settings, scId, workingDir, command);
        }
    }

    public static TerminalResult executeLocalShell(
            AiAgentSettings settings,
            String scId,
            File workingDir,
            String command
    ) {
        String shellPath = settings.getShellPath();
        if (!new File(shellPath).exists()) {
            return new TerminalResult(127, "Shell binary not found: " + shellPath, AiAgentSettings.TERMINAL_MODE_LOCAL_SHELL);
        }
        try {
            ProcessBuilder pb = new ProcessBuilder(shellPath, "-c", command);
            pb.directory(workingDir);
            pb.redirectErrorStream(true);

            Map<String, String> env = pb.environment();
            env.put("PWD", workingDir.getAbsolutePath());
            env.put("PROJECT_DIR", workingDir.getAbsolutePath());
            env.put("SC_ID", scId != null ? scId : "");
            String existingPath = env.get("PATH");
            String termuxBin = "/data/data/com.termux/files/usr/bin";
            if (new File(termuxBin).isDirectory()) {
                env.put("PATH", termuxBin + ":" + (existingPath != null ? existingPath : "/system/bin:/system/xbin"));
            }

            Process process = pb.start();
            StringBuilder output = new StringBuilder();
            Thread readerThread = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    char[] buf = new char[1024];
                    int read;
                    while ((read = reader.read(buf)) != -1) {
                        if (output.length() < MAX_OUTPUT_CHARS) {
                            int remaining = MAX_OUTPUT_CHARS - output.length();
                            output.append(buf, 0, Math.min(read, remaining));
                        }
                    }
                } catch (IOException ignored) {
                }
            });
            readerThread.start();

            boolean finished = process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                readerThread.join(1000);
                output.append("\n[Command timed out after ").append(COMMAND_TIMEOUT_SECONDS).append("s]");
                return new TerminalResult(124, output.toString().trim(), AiAgentSettings.TERMINAL_MODE_LOCAL_SHELL);
            }
            readerThread.join(1500);
            int code = process.exitValue();
            String text = output.toString().trim();
            if (text.isEmpty()) {
                text = "(completed with exit code " + code + ")";
            }
            return new TerminalResult(code, text, AiAgentSettings.TERMINAL_MODE_LOCAL_SHELL);
        } catch (Exception e) {
            return new TerminalResult(1, "Shell error: " + e.getMessage(), AiAgentSettings.TERMINAL_MODE_LOCAL_SHELL);
        }
    }

    public static TerminalResult executeViaTermux(Context context, File workingDir, String command) {
        if (!isPackageInstalled(context, "com.termux")) {
            return new TerminalResult(1, "Termux (com.termux) is not installed on this device.", AiAgentSettings.TERMINAL_MODE_TERMUX);
        }
        try {
            Intent intent = new Intent("com.termux.RUN_COMMAND");
            intent.setComponent(new ComponentName("com.termux", "com.termux.app.RunCommandService"));
            intent.putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash");
            intent.putExtra("com.termux.RUN_COMMAND_ARGUMENTS", new String[]{"-lc", command});
            intent.putExtra("com.termux.RUN_COMMAND_WORKDIR", workingDir.getAbsolutePath());
            intent.putExtra("com.termux.RUN_COMMAND_BACKGROUND", false);
            intent.putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0");

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
            return new TerminalResult(
                    0,
                    "Dispatched to Termux in " + workingDir.getAbsolutePath() + ":\n$ " + command,
                    AiAgentSettings.TERMINAL_MODE_TERMUX
            );
        } catch (SecurityException se) {
            return new TerminalResult(
                    1,
                    "Termux RUN_COMMAND permission denied. Enable 'allow-external-apps = true' in ~/.termux/termux.properties and grant RUN_COMMAND permission.",
                    AiAgentSettings.TERMINAL_MODE_TERMUX
            );
        } catch (Exception e) {
            return new TerminalResult(1, "Failed to start Termux command: " + e.getMessage(), AiAgentSettings.TERMINAL_MODE_TERMUX);
        }
    }

    public static TerminalResult launchOpenCodePairInTermux(Context context, File workingDir, int port) {
        String cmd = "cd " + quoteShell(workingDir.getAbsolutePath()) + " && opencode pair --port " + port;
        return executeViaTermux(context, workingDir, cmd);
    }

    public static TerminalResult executeViaOpenCodeServer(
            String scId,
            AiAgentSettings settings,
            File workingDir,
            String command
    ) {
        try {
            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .build();

            String baseUrl = settings.getOpenCodeBaseUrl();
            String prefix = settings.getOpenCodeApiPrefix();
            String sessionId = OpenCodePairProvider.ensureSession(client, baseUrl, prefix, scId, settings, workingDir);

            JsonObject body = new JsonObject();
            body.addProperty("command", command);
            body.addProperty("agent", "build");

            Request.Builder reqBuilder = new Request.Builder()
                    .url(baseUrl + prefix + "/session/" + sessionId + "/shell")
                    .post(RequestBody.create(GSON.toJson(body), JSON_TYPE))
                    .addHeader("x-opencode-directory", workingDir.getAbsolutePath());

            try (Response response = OpenCodePairProvider.executeWithAuth(client, reqBuilder, settings)) {
                String respBody = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()) {
                    return new TerminalResult(response.code(), "OpenCode shell HTTP " + response.code() + ": " + respBody,
                            AiAgentSettings.TERMINAL_MODE_OPENCODE_SHELL);
                }
                String parsed = parseOpenCodeText(respBody);
                return new TerminalResult(0, parsed.isEmpty() ? respBody : parsed,
                        AiAgentSettings.TERMINAL_MODE_OPENCODE_SHELL);
            }
        } catch (Exception e) {
            return new TerminalResult(1, "OpenCode shell error: " + e.getMessage(),
                    AiAgentSettings.TERMINAL_MODE_OPENCODE_SHELL);
        }
    }

    public static TerminalResult applyFileEdit(
            Context context,
            String scId,
            AiAgentSettings settings,
            String relativePath,
            String newContent
    ) {
        File rootDir = settings.resolveProjectDir(scId);
        try {
            String cleanRel = relativePath == null ? "" : relativePath.trim();
            while (cleanRel.startsWith("/")) {
                cleanRel = cleanRel.substring(1);
            }
            if (cleanRel.isEmpty()) {
                return new TerminalResult(1, "Invalid target path.", "file");
            }
            File target = new File(rootDir, cleanRel);
            String canonicalRoot = rootDir.getCanonicalPath();
            String canonicalTarget = target.getCanonicalPath();
            if (!canonicalTarget.equals(canonicalRoot)
                    && !canonicalTarget.startsWith(canonicalRoot + File.separator)) {
                return new TerminalResult(1, "Blocked path outside project directory: " + relativePath, "file");
            }

            File parent = target.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            if (settings.isTerminalEnabled()
                    && AiAgentSettings.TERMINAL_MODE_LOCAL_SHELL.equals(settings.getTerminalMode())) {
                String marker = "SKETCHWARE_EOF_" + System.currentTimeMillis();
                String script = "mkdir -p " + quoteShell(parent != null ? parent.getAbsolutePath() : rootDir.getAbsolutePath())
                        + " && cat <<'" + marker + "' > " + quoteShell(target.getAbsolutePath()) + "\n"
                        + (newContent != null ? newContent : "") + "\n"
                        + marker;
                TerminalResult res = executeLocalShell(settings, scId, rootDir, script);
                if (res.isSuccess()) {
                    return new TerminalResult(0, "Applied edit via Terminal to " + cleanRel, res.modeUsed);
                }
            }

            FileUtil.writeFile(target.getAbsolutePath(), newContent != null ? newContent : "");
            return new TerminalResult(0, "Applied edit to " + cleanRel, "file");
        } catch (Exception e) {
            return new TerminalResult(1, "Failed to apply edit: " + e.getMessage(), "file");
        }
    }

    public static List<String> extractShellCommands(String markdown) {
        List<String> commands = new ArrayList<>();
        if (markdown == null || markdown.isEmpty()) return commands;
        Matcher matcher = CODE_FENCE_PATTERN.matcher(markdown);
        while (matcher.find()) {
            String lang = matcher.group(1).trim().toLowerCase();
            String code = matcher.group(2).trim();
            if (code.isEmpty()) continue;
            if (lang.equals("bash") || lang.equals("sh") || lang.equals("shell") || lang.equals("zsh")) {
                commands.add(code);
            }
        }
        return commands;
    }

    public static List<FileEditPatch> extractFileEdits(String markdown) {
        List<FileEditPatch> patches = new ArrayList<>();
        if (markdown == null || markdown.isEmpty()) return patches;
        Matcher matcher = CODE_FENCE_PATTERN.matcher(markdown);
        while (matcher.find()) {
            String tag = matcher.group(1).trim();
            String content = matcher.group(2);
            if (tag.startsWith("edit:")) {
                String path = tag.substring("edit:".length()).trim();
                if (!path.isEmpty()) {
                    patches.add(new FileEditPatch(path, content));
                }
            }
        }
        return patches;
    }

    static String parseOpenCodeText(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) return "";
        try {
            JsonElement root = GSON.fromJson(rawJson, JsonElement.class);
            if (root == null || !root.isJsonObject()) return rawJson;
            JsonObject obj = root.getAsJsonObject();
            StringBuilder sb = new StringBuilder();
            if (obj.has("parts") && obj.get("parts").isJsonArray()) {
                JsonArray parts = obj.getAsJsonArray("parts");
                for (JsonElement partEl : parts) {
                    if (!partEl.isJsonObject()) continue;
                    JsonObject part = partEl.getAsJsonObject();
                    String type = part.has("type") ? part.get("type").getAsString() : "";
                    if ("text".equals(type) && part.has("text")) {
                        if (sb.length() > 0) sb.append("\n");
                        sb.append(part.get("text").getAsString());
                    } else if ("tool".equals(type) || "tool-invocation".equals(type)) {
                        String toolName = part.has("tool") ? part.get("tool").getAsString() : "tool";
                        if (sb.length() > 0) sb.append("\n");
                        sb.append("[tool: ").append(toolName).append("]");
                    }
                }
            }
            if (sb.length() > 0) return sb.toString().trim();
            if (obj.has("content") && obj.get("content").isJsonPrimitive()) {
                return obj.get("content").getAsString();
            }
            if (obj.has("output") && obj.get("output").isJsonPrimitive()) {
                return obj.get("output").getAsString();
            }
            return rawJson;
        } catch (Exception ignored) {
            return rawJson;
        }
    }

    private static boolean isPackageInstalled(Context context, String pkg) {
        try {
            context.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private static String quoteShell(String s) {
        return "'" + s.replace("'", "'\"'\"'") + "'";
    }
}
