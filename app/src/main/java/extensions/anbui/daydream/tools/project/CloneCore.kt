package extensions.anbui.daydream.tools.project

import android.app.Activity
import android.util.Log
import android.widget.TextView
import extensions.anbui.daydream.configs.Configs
import extensions.anbui.daydream.file.FileUtils
import extensions.anbui.daydream.tools.ToolCore
import java.io.File
import a.a.a.wq

object CloneCore {

    var TAG: String = Configs.universalTAG + "CloneCore"

    @JvmStatic
    fun startNow(projectID: String?, statusTextView: TextView?): Boolean {
        if (projectID == null || projectID.isEmpty()) return false
        val newID = a.a.a.lC.b()

        val srcData = wq.b(projectID)
        val dstData = wq.b(newID)
        val srcInfo = wq.c(projectID) + "/project"
        val dstInfo = wq.c(newID) + "/"
        val srcFonts = wq.d() + File.separator + projectID + "/"
        val dstFonts = wq.d() + File.separator + newID + "/"
        val srcIcons = wq.e() + File.separator + projectID + "/"
        val dstIcons = wq.e() + File.separator + newID + "/"
        val srcImages = wq.g() + File.separator + projectID + "/"
        val dstImages = wq.g() + File.separator + newID + "/"
        val srcSounds = wq.t() + File.separator + projectID + "/"
        val dstSounds = wq.t() + File.separator + newID + "/"

        if (!FileUtils.isFileExist(srcData)) return false
        if (FileUtils.isFileExist(dstData + "/logic")) return false

        try {
            updateStatus(statusTextView, "Cloning data...")
            FileUtils.copyDirectory(srcData + "/", dstData + "/")
            updateStatus(statusTextView, "Cloning info...")
            FileUtils.copyFile(srcInfo, dstInfo)
            updateStatus(statusTextView, "Cloning fonts...")
            FileUtils.copyDirectory(srcFonts, dstFonts)
            updateStatus(statusTextView, "Cloning icons...")
            FileUtils.deleteRecursive(File(dstIcons))
            FileUtils.copyDirectory(srcIcons, dstIcons)
            val clonedIcon = File(dstIcons, "icon.png")
            if (clonedIcon.exists()) {
                clonedIcon.setLastModified(System.currentTimeMillis())
            }
            updateStatus(statusTextView, "Cloning images...")
            FileUtils.copyDirectory(srcImages, dstImages)
            updateStatus(statusTextView, "Cloning sounds...")
            FileUtils.copyDirectory(srcSounds, dstSounds)
            updateStatus(statusTextView, "Fixing ID...")
            ToolCore.fixID(newID)
            Log.i(TAG, "Cloned: $dstData/")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Clone failed: " + e.message, e)
            return false
        }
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