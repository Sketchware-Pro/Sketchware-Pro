package pro.sketchware.activities.libraries

import android.content.Context
import com.besome.sketch.beans.ProjectLibraryBean
import com.besome.sketch.editor.manage.library.LibraryItemView
import mod.jbk.build.BuiltInLibraries
import pro.sketchware.R

class DownloadBuiltInLibrariesItemView(context: Context) : LibraryItemView(context) {

    override fun setData(projectLibraryBean: ProjectLibraryBean?) {
        val ready = BuiltInLibraries.areBuiltInLibrariesReady()
        val installedVersion = BuiltInLibraries.getInstalledBuiltInLibrariesVersion()

        icon.setImageResource(R.drawable.ic_mtrl_download)
        title.setText(R.string.download_libraries_title)
        description.text = if (ready && !installedVersion.isNullOrEmpty()) {
            context.getString(R.string.download_libraries_installed_version, installedVersion)
        } else {
            context.getString(R.string.download_libraries_not_installed)
        }
        enabled.text = if (ready) "READY" else "MISSING"
        enabled.isSelected = ready
    }
}
