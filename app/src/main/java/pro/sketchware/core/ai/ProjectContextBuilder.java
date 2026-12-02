package pro.sketchware.core.ai;

import java.io.File;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;

import a.a.a.lC;
import a.a.a.yB;

public final class ProjectContextBuilder {
    private static final int MAX_LISTED_PATHS = 80;

    private ProjectContextBuilder() {
    }

    public static String buildContextSummary(String scId, AiAgentSettings settings) {
        HashMap<String, Object> metadata = lC.b(scId);
        String appName = metadata != null ? yB.c(metadata, "my_ws_name") : "";
        String pkgName = metadata != null ? yB.c(metadata, "my_sc_pkg_name") : "";
        File rootDir = settings.resolveProjectDir(scId);

        StringBuilder sb = new StringBuilder();
        sb.append("You are an Android/Sketchware AI coding assistant scoped to the active project.\n");
        sb.append("Project ID (sc_id): ").append(scId).append("\n");
        if (!appName.isEmpty()) {
            sb.append("Project Name: ").append(appName).append("\n");
        }
        if (!pkgName.isEmpty()) {
            sb.append("Package Name: ").append(pkgName).append("\n");
        }
        sb.append("Workspace Mode: ").append(settings.getWorkspaceMode()).append("\n");
        sb.append("Working Directory: ").append(rootDir.getAbsolutePath()).append("\n");
        sb.append("Terminal Ready: ").append(settings.isTerminalReady())
                .append(" (mode=").append(settings.getTerminalMode()).append(")\n\n");

        sb.append("When proposing shell edits or commands to execute in the project's Terminal, wrap them in ```bash ... ``` blocks.\n");
        sb.append("When proposing direct file writes, you may use ```edit:relative/path/to/File.java ... ``` blocks.\n\n");

        sb.append("Project Files (sample):\n");
        int[] count = {0};
        appendTree(rootDir, rootDir, 0, count, sb);
        if (count[0] == 0) {
            sb.append("(directory currently empty)\n");
        }
        return sb.toString();
    }

    private static void appendTree(File root, File dir, int depth, int[] count, StringBuilder sb) {
        if (count[0] >= MAX_LISTED_PATHS || depth > 4) return;
        File[] children = dir.listFiles();
        if (children == null) return;
        Arrays.sort(children, Comparator
                .comparing((File f) -> !f.isDirectory())
                .thenComparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        for (File child : children) {
            if (count[0] >= MAX_LISTED_PATHS) {
                sb.append("... (truncated)\n");
                return;
            }
            String name = child.getName();
            if (name.equals(".git") || name.equals(".gradle") || name.equals("build")) {
                continue;
            }
            String rel = child.getAbsolutePath().substring(root.getAbsolutePath().length());
            if (rel.startsWith(File.separator)) {
                rel = rel.substring(1);
            }
            sb.append("- ").append(rel).append(child.isDirectory() ? "/" : "").append("\n");
            count[0]++;
            if (child.isDirectory()) {
                appendTree(root, child, depth + 1, count, sb);
            }
        }
    }
}
