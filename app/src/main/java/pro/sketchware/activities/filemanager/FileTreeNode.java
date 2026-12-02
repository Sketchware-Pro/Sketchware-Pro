package pro.sketchware.activities.filemanager;

import java.io.File;

public class FileTreeNode {
    public final File file;
    public final int depth;
    public final boolean isDirectory;
    public final boolean isExpanded;
    public final boolean hasChildren;
    public final String relativePath;
    public final String subtitle;

    public FileTreeNode(
            File file,
            int depth,
            boolean isDirectory,
            boolean isExpanded,
            boolean hasChildren,
            String relativePath,
            String subtitle
    ) {
        this.file = file;
        this.depth = depth;
        this.isDirectory = isDirectory;
        this.isExpanded = isExpanded;
        this.hasChildren = hasChildren;
        this.relativePath = relativePath;
        this.subtitle = subtitle;
    }
}
