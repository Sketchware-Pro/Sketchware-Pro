package extensions.anbui.daydream.tools.project

import android.app.Activity
import androidx.appcompat.app.AlertDialog
import android.content.Intent
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import extensions.anbui.daydream.activity.project.DayDreamBackupTool
import extensions.anbui.daydream.configs.Configs
import extensions.anbui.daydream.ui.DialogUtils
import extensions.anbui.daydream.file.FileUtils
import extensions.anbui.daydream.file.FilesTools
import extensions.anbui.daydream.project.GetProjectInfo
import pro.sketchware.activities.main.activities.MainActivity
import java.io.File
import java.nio.file.Path
import pro.sketchware.R
import a.a.a.wq
import a.a.a.lC

object RemoveCore {
    var TAG: String = Configs.universalTAG + "RemoveCore"

    @JvmStatic
    fun showDialogNow(activity: Activity, projectID: String?) {
        val projectName = if (projectID != null) GetProjectInfo.getProjectName(projectID) else "Project"
        DialogUtils.threeDialog(
            activity,
            "Remove $projectName",
            "Do you want to remove the project? The data will not be restored. You can back it up before removing.",
            "Remove",
            "Cancel",
            "Backup",
            true,
            R.drawable.ic_mtrl_delete,
            true,
            { startNow(activity, projectID) },
            null,
            {
                val intent = Intent(activity, DayDreamBackupTool::class.java).apply {
                    putExtra("sc_id", projectID)
                }
                activity.startActivity(intent)
            }, null
        )
    }

    @JvmStatic
    fun startNow(activity: Activity?, projectID: String?) {
        var progressDialog : AlertDialog? = null

        val progressView: View =
            LayoutInflater.from(activity).inflate(R.layout.progress_msg_box, null)
        val progressText = progressView.findViewById<TextView?>(R.id.tv_progress)
        progressText?.text =
            if (projectID.equals(Configs.defaultQuickLookProjectID)) "Cleaning up..." else "Removing..."

        activity?.let {
            progressDialog = MaterialAlertDialogBuilder(it)
                .setView(progressView)
                .setCancelable(false)
                .create()
            progressDialog?.show()
        }

        Thread {
            startRemove(projectID, progressText)
            activity?.let { act ->
                if (projectID != null) {
                    try {
                        lC.a(act, projectID)
                    } catch (e: Exception) {
                        Log.e(TAG, "lC.a cleanup failed: ", e)
                    }
                }
            }
            activity?.runOnUiThread {
                progressDialog?.dismiss()
                if (!projectID.equals(Configs.defaultQuickLookProjectID)) {
                    DialogUtils.oneDialog(
                        activity,
                        "Done",
                        "Removed your project.",
                        "OK",
                        true,
                        R.drawable.ic_mtrl_check,
                        true, null, null
                    )
                }

                if (activity is MainActivity) {
                    activity.n()
                }
            }
        }.start()
    }

    private fun safeDelete(pathStr: String?) {
        if (pathStr == null || pathStr.isEmpty()) return
        try {
            val file = File(pathStr)
            if (file.exists()) {
                FilesTools.deleteFileOrDirectory(file.toPath())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Deleting $pathStr failed: ", e)
        }
    }

    @JvmStatic
    fun startRemove(projectID: String?, statusTextView: TextView?) {
        if (projectID == null || projectID.isEmpty()) return

        updateStatus(statusTextView, "Removing data...")
        safeDelete(wq.b(projectID))
        safeDelete(FileUtils.getInternalStorageDir() + Configs.projectDataFolderDir + projectID)

        updateStatus(statusTextView, "Removing project info...")
        safeDelete(wq.c(projectID))
        safeDelete(FileUtils.getInternalStorageDir() + Configs.projectInfoFolderDir + projectID)

        updateStatus(statusTextView, "Removing fonts...")
        safeDelete(wq.d() + File.separator + projectID)
        safeDelete(FileUtils.getInternalStorageDir() + Configs.resFontsFolderDir + projectID)

        updateStatus(statusTextView, "Removing icons...")
        safeDelete(wq.e() + File.separator + projectID)
        safeDelete(FileUtils.getInternalStorageDir() + Configs.resIconsFolderDir + projectID)

        updateStatus(statusTextView, "Removing images...")
        safeDelete(wq.g() + File.separator + projectID)
        safeDelete(FileUtils.getInternalStorageDir() + Configs.resImagesFolderDir + projectID)

        updateStatus(statusTextView, "Removing sounds...")
        safeDelete(wq.t() + File.separator + projectID)
        safeDelete(FileUtils.getInternalStorageDir() + Configs.resSoundsFolderDir + projectID)

        updateStatus(statusTextView, "Removing unsaved data...")
        safeDelete(wq.a(projectID))
        safeDelete(FileUtils.getInternalStorageDir() + Configs.projectUnsavedDataFolderDir + projectID)

        updateStatus(statusTextView, "Removing temporary files...")
        safeDelete(wq.d(projectID))
        safeDelete(FileUtils.getInternalStorageDir() + Configs.projectMySourceFolderDir + projectID)

        updateStatus(statusTextView, "Removing Git...")
        safeDelete(wq.getAbsolutePathOf(Configs.gitFolderDir + projectID))
        safeDelete(FileUtils.getInternalStorageDir() + Configs.gitFolderDir + projectID)
    }

    private fun updateStatus(statusTextView: TextView?, msg: String?) {
        Log.i(TAG, "updateStatus: $msg")
        if (statusTextView == null || statusTextView.context == null) return
        val context = statusTextView.context
        if (context is Activity) {
            context.runOnUiThread {
                statusTextView.text = msg
            }
        }
    }
}