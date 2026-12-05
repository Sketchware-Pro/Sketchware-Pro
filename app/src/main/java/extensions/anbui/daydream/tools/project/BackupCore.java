package extensions.anbui.daydream.tools.project;

import android.app.Activity;
import android.util.Log;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import extensions.anbui.daydream.configs.Configs;
import extensions.anbui.daydream.file.FileUtils;
import extensions.anbui.daydream.project.GetProjectInfo;
import extensions.anbui.daydream.project.ProjectDecryptor;
import extensions.anbui.daydream.secret.SecretUtils;
import extensions.anbui.daydream.settings.SkSettings;

public class BackupCore {

    public static String TAG = Configs.universalTAG + "BackupCore";
    public static String backedupFilePath = "";

    public static boolean backup(String projectID, TextView statusTextView, String backupFileName, boolean locallibs, boolean customblocks, boolean includeApis, boolean includeGit) {
        Log.i(TAG, "backup: " + projectID);
        boolean result = true;
        try {
            FileUtils.deleteRecursive(new File(FileUtils.getInternalStorageDir() + Configs.tempBackupDayDreamFolderDir));
        } catch (Exception e) {
            Log.e(TAG, Objects.requireNonNull(e.getMessage()));
        }
        ProjectFileManager.copyData(projectID,
                a.a.a.wq.b(projectID),
                FileUtils.getInternalStorageDir() + Configs.tempBackupDayDreamFolderDir + "data/",
                statusTextView,
                customblocks,
                includeGit);

        updateStatus(statusTextView, "Copying fonts...");
        ProjectFileManager.copyResources(projectID,
                a.a.a.wq.d() + File.separator + projectID,
                FileUtils.getInternalStorageDir() + Configs.tempBackupDayDreamFolderDir + "resources/fonts/",
                null);

        updateStatus(statusTextView, "Copying icons...");
        ProjectFileManager.copyResources(projectID,
                a.a.a.wq.e() + File.separator + projectID,
                FileUtils.getInternalStorageDir() + Configs.tempBackupDayDreamFolderDir + "resources/icons/",
                null);

        updateStatus(statusTextView, "Copying images...");
        ProjectFileManager.copyResources(projectID,
                a.a.a.wq.g() + File.separator + projectID,
                FileUtils.getInternalStorageDir() + Configs.tempBackupDayDreamFolderDir + "resources/images/",
                null);

        updateStatus(statusTextView, "Copying sounds...");
        ProjectFileManager.copyResources(projectID,
                a.a.a.wq.t() + File.separator + projectID,
                FileUtils.getInternalStorageDir() + Configs.tempBackupDayDreamFolderDir + "resources/sounds/",
                null);

        if (locallibs)
            ProjectFileManager.copyLocalLibrary(projectID,
                    a.a.a.wq.getAbsolutePathOf(Configs.projectLocalLibFolderDir),
                    FileUtils.getInternalStorageDir() + Configs.tempBackupDayDreamFolderDir + "local_libs/",
                    false,
                    statusTextView);

        updateStatus(statusTextView, "Copying project info...");
        ProjectFileManager.copyProperties(projectID,
                a.a.a.wq.c(projectID) + File.separator + "project",
                FileUtils.getInternalStorageDir() + Configs.tempBackupDayDreamFolderDir,
                null);

        if (!includeApis)
            ProjectDecryptor.saveEncryptedFile(FileUtils.getInternalStorageDir() + Configs.tempBackupDayDreamFolderDir + "data/library", SecretUtils.hideLibrary(projectID));

        String fileName = backupFileName + ".swb";
        if (backupFileName.isEmpty())
            fileName = GetProjectInfo.getProjectName(projectID) + "-" + GetProjectInfo.getVersionName(projectID) + "-" + GetProjectInfo.getVersionCode(projectID) + "-" + System.currentTimeMillis() / 1000L + ".swb";

        String backupDir = FileUtils.getInternalStorageDir() + SkSettings.getBackupDir() + GetProjectInfo.getProjectName(projectID) + "/";
        if(!FileUtils.createDirectory(backupDir)) result = false;
        try {
            if (result) {
                updateStatus(statusTextView, "Creating backup...");
                File tempRoot = new File(FileUtils.getInternalStorageDir() + Configs.tempBackupDayDreamFolderDir);
                try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(backupDir + fileName))) {
                    zipDirectory(tempRoot, tempRoot, zos);
                }
            }
            backedupFilePath = backupDir + fileName;
            Log.i(TAG, "backup: " + backedupFilePath);
        } catch (Exception e) {
            result = false;
            Log.e(TAG, Objects.requireNonNull(e.getMessage()));
        }
        updateStatus(statusTextView, "Cleaning up...");
        try {
        FileUtils.deleteRecursive(new File(FileUtils.getInternalStorageDir() + Configs.tempBackupDayDreamFolderDir));
        } catch (Exception e) {
            Log.e(TAG, Objects.requireNonNull(e.getMessage()));
        }
        return result;
    }

    private static void updateStatus(TextView statusTextView, String msg) {
        Log.i(TAG, "updateStatus: " + msg);
        if (statusTextView == null || statusTextView.getContext() == null) return;
        ((Activity) statusTextView.getContext()).runOnUiThread(() -> statusTextView.setText(msg));
    }

    private static void zipDirectory(File rootDir, File currentDir, ZipOutputStream zos) throws IOException {
        File[] children = currentDir.listFiles();
        if (children == null) return;
        byte[] buffer = new byte[8192];
        for (File child : children) {
            String entryName = rootDir.toURI().relativize(child.toURI()).getPath();
            if (child.isDirectory()) {
                if (!entryName.endsWith("/")) entryName += "/";
                zos.putNextEntry(new ZipEntry(entryName));
                zos.closeEntry();
                zipDirectory(rootDir, child, zos);
            } else {
                zos.putNextEntry(new ZipEntry(entryName));
                try (FileInputStream fis = new FileInputStream(child)) {
                    int len;
                    while ((len = fis.read(buffer)) > 0) {
                        zos.write(buffer, 0, len);
                    }
                }
                zos.closeEntry();
            }
        }
    }
}
