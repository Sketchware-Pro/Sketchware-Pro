package extensions.anbui.daydream.tools.project

import android.util.Log
import extensions.anbui.daydream.configs.Configs
import extensions.anbui.daydream.file.FileUtils
import extensions.anbui.daydream.file.FilesTools
import extensions.anbui.daydream.tools.ToolCore
import java.io.File
import java.nio.file.Path
import a.a.a.wq

object CleanUpCore {

    var TAG: String = Configs.universalTAG + "CleanUpCore"

    @JvmStatic
    fun removeTemporaryFiles(projectID: String?): Boolean {
        if (projectID == null || projectID.isEmpty()) return false
        var success = false
        try {
            val customMySc = File(wq.d(projectID))
            if (customMySc.exists()) {
                FilesTools.deleteFileOrDirectory(customMySc.toPath())
                success = true
            }
            val defaultMySc = File(FileUtils.getInternalStorageDir() + Configs.projectMySourceFolderDir + projectID)
            if (defaultMySc.exists()) {
                FilesTools.deleteFileOrDirectory(defaultMySc.toPath())
                success = true
            }
            Log.i(TAG, "Cleaned temporary files for: $projectID")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Clean failed: " + e.message, e)
            return false
        }
    }

    @JvmStatic
    fun cleanUpAfterBuildInDesign(projectID: String?) {
        if (projectID == null || projectID.isEmpty()) return
        val targetDirs = listOf(wq.d(projectID), FileUtils.getInternalStorageDir() + Configs.projectMySourceFolderDir + projectID)
        for (dirPath in targetDirs) {
            val dir = File(dirPath)
            if (!dir.exists()) continue

            for (f in FilesTools.getFilesList(dirPath).orEmpty()) {
                if (!f.name.equals("bin")) {
                    try {
                        FilesTools.deleteFileOrDirectory(f.toPath())
                    } catch (e: Exception) {
                        Log.e(TAG, "Clean build error: ", e)
                    }
                }
            }

            val binDir = File(dir, "bin")
            if (binDir.exists()) {
                for (f in binDir.listFiles().orEmpty()) {
                    if (!f.name.endsWith(".apk")) {
                        try {
                            FilesTools.deleteFileOrDirectory(f.toPath())
                        } catch (e: Exception) {
                            Log.e(TAG, "Clean bin error: ", e)
                        }
                    }
                }
            }
        }
    }

    @JvmStatic
    fun cleanAfterExitDesign(projectID: String?): Boolean {
        try {
            FilesTools.deleteFileOrDirectory(Path.of(ToolCore.getTempImageFilePath(projectID)))
            Log.i(
                TAG, "removeTemporaryFilesAfterExitDesign: " + ToolCore.getTempImageFilePath(Configs.currentProjectID)
            )
            return true
        } catch (e: Exception) {
            Log.e(TAG, "removeTemporaryFilesAfterExitDesign: " + e.message, e)
            return false
        }
    }
}