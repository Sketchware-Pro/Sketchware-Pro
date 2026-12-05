package extensions.anbui.daydream.project

import android.util.Log
import com.besome.sketch.beans.ProjectFileBean
import com.google.gson.Gson
import extensions.anbui.daydream.configs.Configs
import extensions.anbui.daydream.file.FileUtils
import extensions.anbui.daydream.settings.DayDreamProjectSettings
import java.io.File

object ProjectUnsavedData {
    var TAG: String = "ProjectUnsavedData"

    @JvmStatic
    fun getProjectFilePath(projectID: String, fileKey: String): String {
        // 1. Check wq.a (unsaved/bak)
        try {
            val f1 = File(a.a.a.wq.a(projectID), fileKey)
            if (f1.exists() && f1.length() > 0) return f1.absolutePath
        } catch (ignored: Exception) {}

        // 2. Check wq.b (data)
        try {
            val f2 = File(a.a.a.wq.b(projectID), fileKey)
            if (f2.exists() && f2.length() > 0) return f2.absolutePath
        } catch (ignored: Exception) {}

        // 3. Fallback to FileUtils paths
        val unsavedDir = FileUtils.getInternalStorageDir() + Configs.projectUnsavedDataFolderDir + projectID
        val f3 = File(unsavedDir, fileKey)
        if (f3.exists() && f3.length() > 0) return f3.absolutePath

        val dataDir = FileUtils.getInternalStorageDir() + Configs.projectDataFolderDir + projectID
        val f4 = File(dataDir, fileKey)
        if (f4.exists() && f4.length() > 0) return f4.absolutePath

        return try {
            File(a.a.a.wq.b(projectID), fileKey).absolutePath
        } catch (e: Exception) {
            f4.absolutePath
        }
    }

    @JvmStatic
    fun saveProjectFile(projectID: String, fileKey: String, content: String): Boolean {
        var savedAny = false

        // 1. Save to wq.a (unsaved)
        try {
            val f1 = File(a.a.a.wq.a(projectID), fileKey)
            f1.parentFile?.mkdirs()
            if (ProjectDecryptor.saveEncryptedFile(f1.absolutePath, content)) {
                savedAny = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "saveProjectFile wq.a: ", e)
        }

        // 2. Save to wq.b (data)
        try {
            val f2 = File(a.a.a.wq.b(projectID), fileKey)
            f2.parentFile?.mkdirs()
            if (ProjectDecryptor.saveEncryptedFile(f2.absolutePath, content)) {
                savedAny = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "saveProjectFile wq.b: ", e)
        }

        // 3. Fallback to FileUtils paths if different
        try {
            val unsavedDir = FileUtils.getInternalStorageDir() + Configs.projectUnsavedDataFolderDir + projectID
            val f3 = File(unsavedDir, fileKey)
            if (f3.parentFile?.exists() == true) {
                ProjectDecryptor.saveEncryptedFile(f3.absolutePath, content)
            }

            val dataDir = FileUtils.getInternalStorageDir() + Configs.projectDataFolderDir + projectID
            val f4 = File(dataDir, fileKey)
            if (f4.parentFile?.exists() == true) {
                ProjectDecryptor.saveEncryptedFile(f4.absolutePath, content)
            }
        } catch (ignored: Exception) {}

        return savedAny
    }

    @JvmStatic
    fun renameActivity(projectID: String, oldName: String, newName: String): Boolean {
        if (oldName == newName) return false
        if (oldName.equals("main", ignoreCase = true) || oldName.equals("MainActivity", ignoreCase = true)) {
            Log.e(TAG, "renameActivity: MainActivity cannot be renamed")
            return false
        }
        if (newName.equals("main", ignoreCase = true) || newName.equals("MainActivity", ignoreCase = true)) {
            Log.e(TAG, "renameActivity: Cannot rename activity to main")
            return false
        }

        val oldXml = "$oldName.xml"
        val newXml = "$newName.xml"
        val oldDrawerXml = "_drawer_$oldXml"
        val newDrawerXml = "_drawer_$newXml"

        val oldJavaName = ProjectFileBean.getJavaName(oldName)
        val newJavaName = ProjectFileBean.getJavaName(newName)
        val oldActivityName = ProjectFileBean.getActivityName(oldName)
        val newActivityName = ProjectFileBean.getActivityName(newName)
        val oldLegacyJava = ProjectFileBean.getJavaName(oldName)
        val newLegacyJava = ProjectFileBean.getJavaName(newName)

        // 1. In-memory cache migration on eC (jC.a)
        try {
            val eC = a.a.a.jC.a
            if (eC != null && eC.a == projectID) {
                try { eC.j() } catch (ignored: Exception) {}
                try { eC.e() } catch (ignored: Exception) {}

                // Migrate Views (c)
                if (eC.c != null) {
                    val views = eC.c.remove(oldXml)
                    if (views != null) {
                        eC.c[newXml] = views
                    }
                    val drawerViews = eC.c.remove(oldDrawerXml)
                    if (drawerViews != null) {
                        eC.c[newDrawerXml] = drawerViews
                    }
                    val oldFab = oldXml + "_fab"
                    val newFab = newXml + "_fab"
                    val fabViews = eC.c.remove(oldFab)
                    if (fabViews != null) {
                        eC.c[newFab] = fabViews
                    }
                    val keys = ArrayList(eC.c.keys)
                    for (k in keys) {
                        if (k.startsWith("$oldName-")) {
                            val newK = "$newName-" + k.substring("$oldName-".length)
                            val v = eC.c.remove(k)
                            if (v != null) {
                                eC.c[newK] = v
                            }
                        }
                    }
                }

                // Migrate Root Views (j)
                if (eC.j != null) {
                    val root = eC.j.remove(oldXml)
                    if (root != null) {
                        eC.j[newXml] = root
                    }
                    val drawerRoot = eC.j.remove(oldDrawerXml)
                    if (drawerRoot != null) {
                        eC.j[newDrawerXml] = drawerRoot
                    }
                }

                // Migrate Logic Blocks (d)
                if (eC.d != null) {
                    val blocks = eC.d.remove(oldJavaName) ?: eC.d.remove(oldLegacyJava)
                    if (blocks != null) {
                        eC.d[newJavaName] = blocks
                        eC.d[newLegacyJava] = blocks
                    }
                }

                // Migrate Variables (e)
                if (eC.e != null) {
                    val vars = eC.e.remove(oldJavaName) ?: eC.e.remove(oldLegacyJava)
                    if (vars != null) {
                        eC.e[newJavaName] = vars
                        eC.e[newLegacyJava] = vars
                    }
                }

                // Migrate Lists (f)
                if (eC.f != null) {
                    val lists = eC.f.remove(oldJavaName) ?: eC.f.remove(oldLegacyJava)
                    if (lists != null) {
                        eC.f[newJavaName] = lists
                        eC.f[newLegacyJava] = lists
                    }
                }

                // Migrate Moreblocks (g)
                if (eC.g != null) {
                    val moreblocks = eC.g.remove(oldJavaName) ?: eC.g.remove(oldLegacyJava)
                    if (moreblocks != null) {
                        eC.g[newJavaName] = moreblocks
                        eC.g[newLegacyJava] = moreblocks
                    }
                }

                // Migrate Components (h)
                if (eC.h != null) {
                    val comps = eC.h.remove(oldJavaName) ?: eC.h.remove(oldLegacyJava)
                    if (comps != null) {
                        eC.h[newJavaName] = comps
                        eC.h[newLegacyJava] = comps
                    }
                }

                // Migrate Events (i)
                if (eC.i != null) {
                    val events = eC.i.remove(oldJavaName) ?: eC.i.remove(oldLegacyJava)
                    if (events != null) {
                        eC.i[newJavaName] = events
                        eC.i[newLegacyJava] = events
                    }
                }

                try { eC.j() } catch (ignored: Exception) {}
                try { eC.e() } catch (ignored: Exception) {}
            }
        } catch (e: Exception) {
            Log.e(TAG, "renameActivity eC migration: ", e)
        }

        // 2. On-disk files update (logic, view, file)
        val logicPath = getProjectFilePath(projectID, "logic")
        val viewPath = getProjectFilePath(projectID, "view")
        val filePath = getProjectFilePath(projectID, "file")

        val logic: String = ProjectDecryptor.decryptProjectFile(logicPath) ?: ""
        val view: String = ProjectDecryptor.decryptProjectFile(viewPath) ?: ""
        var file: String = ProjectDecryptor.decryptProjectFile(filePath) ?: ""

        if (file.isEmpty()) {
            val sb = StringBuffer()
            a.a.a.jC.b(projectID)?.a(sb)
            file = sb.toString()
        }

        val logicData: String = if (logic.isNotEmpty()) {
            logic.replace("@$oldJavaName", "@$newJavaName")
                .replace("@$oldLegacyJava", "@$newLegacyJava")
                .replace(oldJavaName, newJavaName)
                .replace(oldLegacyJava, newLegacyJava)
                .replace(oldActivityName, newActivityName)
        } else {
            "@$newJavaName\n"
        }

        val viewData: String = view.replace("@$oldXml", "@$newXml")
            .replace("@$oldXml" + "_fab", "@$newXml" + "_fab")
            .replace("@$oldName-", "@$newName-")
            .replace("@$oldDrawerXml", "@$newDrawerXml")
            .replace("@$oldName\n", "@$newName\n")
            .replace("@_drawer_$oldName\n", "@_drawer_$newName\n")

        val fileData: String = file.replace("\"fileName\":\"$oldName\"", "\"fileName\":\"$newName\"")
            .replace("\"fileName\": \"$oldName\"", "\"fileName\":\"$newName\"")
            .replace("\"fileName\":\"_drawer_$oldName\"", "\"fileName\":\"_drawer_$newName\"")
            .replace("\"fileName\": \"_drawer_$oldName\"", "\"fileName\":\"_drawer_$newName\"")

        saveProjectFile(projectID, "logic", logicData)
        saveProjectFile(projectID, "view", viewData)
        saveProjectFile(projectID, "file", fileData)

        // 3. In-memory cache update on hC
        try {
            val screens = a.a.a.jC.b(projectID)?.b()
            if (screens != null) {
                for (b in screens) {
                    if (b.fileName.equals(oldName, ignoreCase = true)) {
                        b.fileName = newName
                    }
                }
            }
            val customScreens = a.a.a.jC.b(projectID)?.c()
            if (customScreens != null) {
                for (b in customScreens) {
                    if (b.fileName.equals("_drawer_$oldName", ignoreCase = true)) {
                        b.fileName = "_drawer_$newName"
                    }
                }
            }
            a.a.a.jC.b(projectID)?.j()
            a.a.a.jC.b(projectID)?.l()
            a.a.a.jC.b(projectID)?.m()
        } catch (e: Exception) {
            Log.e(TAG, "renameActivity in-memory sync: ", e)
        }

        // 4. Update view_root if present
        try {
            val vrPath = getProjectFilePath(projectID, "view_root")
            val vr = ProjectDecryptor.decryptProjectFile(vrPath)
            if (vr != null && vr.isNotEmpty() && vr.contains("\"$oldXml\"")) {
                val updatedVr = vr.replace("\"$oldXml\"", "\"$newXml\"")
                saveProjectFile(projectID, "view_root", updatedVr)
            }
        } catch (ignored: Exception) {}

        // 5. Rename responsive layout XML files on disk
        try {
            val baseDirs = arrayOf(
                File(a.a.a.wq.b(projectID), "files/resource"),
                File(a.a.a.wq.b(projectID), "res"),
                File(FileUtils.getInternalStorageDir() + Configs.projectDataFolderDir + projectID, "files/resource"),
                File(FileUtils.getInternalStorageDir() + Configs.projectDataFolderDir + projectID, "res")
            )
            for (base in baseDirs) {
                if (base.exists() && base.isDirectory) {
                    val subdirs = base.listFiles { f -> f.isDirectory && f.name.startsWith("layout-") }
                    if (subdirs != null) {
                        for (sd in subdirs) {
                            val oldFile = File(sd, oldXml)
                            if (oldFile.exists()) {
                                oldFile.renameTo(File(sd, newXml))
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "renameActivity responsive layouts rename: ", e)
        }

        try {
            DayDreamProjectSettings.cloneActivitySettings(projectID, projectID, oldName, newName)
        } catch (e: Exception) {
            Log.e(TAG, "renameActivity DayDream settings: ", e)
        }

        return true
    }

    @JvmStatic
    fun cloneActivity(projectID: String, currentName: String, newName: String): Boolean {
        if (currentName == newName) return false

        val logicPath = getProjectFilePath(projectID, "logic")
        val viewPath = getProjectFilePath(projectID, "view")
        val filePath = getProjectFilePath(projectID, "file")

        val logic: String = ProjectDecryptor.decryptProjectFile(logicPath) ?: ""
        val view: String = ProjectDecryptor.decryptProjectFile(viewPath) ?: ""
        var file: String = ProjectDecryptor.decryptProjectFile(filePath) ?: ""

        if (file.isEmpty()) {
            val sb = StringBuffer()
            a.a.a.jC.b(projectID)?.a(sb)
            file = sb.toString()
        }
        if (file.isEmpty()) {
            Log.e(TAG, "cloneActivity: file content is empty")
            return false
        }

        val currentJavaName = ProjectUtils.convertXMLNameToJavaName(currentName, false)
        val newJavaName = ProjectUtils.convertXMLNameToJavaName(newName, false)
        val activityData = ProjectData.collectAllBlocks(currentJavaName, logic)
        val viewData = ProjectData.collectAllBlocks(currentName, view)

        // Find activity JSON line in file
        var currentActivityLine = ""
        for (line in file.lines()) {
            val trimmed = line.trim()
            if (trimmed.contains("\"fileName\":\"$currentName\"") || trimmed.contains("\"fileName\": \"$currentName\"")) {
                currentActivityLine = trimmed
                break
            }
        }
        if (currentActivityLine.isEmpty()) {
            val bean = a.a.a.jC.b(projectID)?.b(currentName)
            if (bean != null) {
                val clonedBean = ProjectFileBean(bean.fileType, newName)
                clonedBean.keyboardSetting = bean.keyboardSetting
                clonedBean.orientation = bean.orientation
                clonedBean.options = bean.options
                currentActivityLine = Gson().toJson(clonedBean)
            } else {
                currentActivityLine = "{\"fileName\":\"$newName\",\"fileType\":0,\"keyboardSetting\":1,\"options\":1,\"orientation\":1}"
            }
        }

        val newActivityLine = if (currentActivityLine.contains("\"fileName\":\"$currentName\"")) {
            currentActivityLine.replace("\"fileName\":\"$currentName\"", "\"fileName\":\"$newName\"")
        } else if (currentActivityLine.contains("\"fileName\": \"$currentName\"")) {
            currentActivityLine.replace("\"fileName\": \"$currentName\"", "\"fileName\":\"$newName\"")
        } else {
            currentActivityLine
        }

        // Insert newActivityLine under @activity in file
        var finalFile = file
        val activityIndex = finalFile.indexOf("@activity")
        if (activityIndex != -1) {
            val nextSection = finalFile.indexOf("@", activityIndex + "@activity".length)
            if (nextSection != -1) {
                finalFile = finalFile.substring(0, nextSection).trimEnd() + "\n" + newActivityLine + "\n" + finalFile.substring(nextSection)
            } else {
                finalFile = finalFile.trimEnd() + "\n" + newActivityLine + "\n"
            }
        } else {
            finalFile = finalFile.trimEnd() + "\n@activity\n" + newActivityLine + "\n"
        }

        // View data
        var finalView = if (viewData.isNotEmpty()) {
            view.trimEnd() + "\n\n" + viewData.trim().replace("@$currentName", "@$newName") + "\n"
        } else {
            view.trimEnd() + "\n\n@$newName\n"
        }

        // Check drawer
        val currentDrawerName = "_drawer_" + currentName
        val newDrawerName = "_drawer_" + newName
        if (view.contains("@$currentDrawerName")) {
            val drawerData = ProjectData.collectAllBlocks(currentDrawerName, view)
            if (drawerData.isNotEmpty()) {
                finalView = finalView.trimEnd() + "\n\n" + drawerData.trim().replace("@$currentDrawerName", "@$newDrawerName") + "\n"
            }
            val drawerFileData = ProjectData.collectAllLines("\"" + currentDrawerName + "\"", file)
            if (drawerFileData.isNotEmpty()) {
                finalFile = finalFile.trimEnd() + "\n" + drawerFileData.trim().replace("\"fileName\":\"$currentDrawerName\"", "\"fileName\":\"$newDrawerName\"") + "\n"
            }
        }

        // Logic data
        val finalLogic = if (activityData.isNotEmpty()) {
            logic.trimEnd() + "\n\n" + activityData.trim().replace(currentJavaName, newJavaName) + "\n"
        } else {
            logic.trimEnd() + "\n\n@$newJavaName\n"
        }

        val savedFile = saveProjectFile(projectID, "file", finalFile)
        val savedView = saveProjectFile(projectID, "view", finalView)
        saveProjectFile(projectID, "logic", finalLogic)

        if (!savedFile || !savedView) {
            Log.e(TAG, "cloneActivity: Failed to save (savedFile=$savedFile, savedView=$savedView)")
            return false
        }

        try {
            DayDreamProjectSettings.cloneActivitySettings(projectID, projectID, currentName, newName)
        } catch (e: Exception) {
            Log.e(TAG, "cloneActivity DayDream settings: ", e)
        }

        return true
    }

    @JvmStatic
    fun importActivity(sourceProjectID: String, targetProjectID: String, sourceName: String, targetName: String): Boolean {
        val srcLogicPath = getProjectFilePath(sourceProjectID, "logic")
        val srcViewPath = getProjectFilePath(sourceProjectID, "view")
        val srcFilePath = getProjectFilePath(sourceProjectID, "file")

        val srcLogic = ProjectDecryptor.decryptProjectFile(srcLogicPath) ?: ""
        val srcView = ProjectDecryptor.decryptProjectFile(srcViewPath) ?: ""
        val srcFile = ProjectDecryptor.decryptProjectFile(srcFilePath) ?: ""

        if (srcView.isEmpty() && srcLogic.isEmpty() && srcFile.isEmpty()) {
            return false
        }

        val srcJavaName = ProjectFileBean.getActivityName(sourceName)
        val targetJavaName = ProjectFileBean.getActivityName(targetName)
        val srcJavaFile = ProjectFileBean.getJavaName(sourceName)
        val targetJavaFile = ProjectFileBean.getJavaName(targetName)
        val srcLegacyJava = ProjectFileBean.getJavaName(sourceName)
        val targetLegacyJava = ProjectFileBean.getJavaName(targetName)

        var activityLogic = "\n" + ProjectData.collectAllBlocks(srcJavaName, srcLogic)
        var activityView = "\n" + ProjectData.collectAllBlocks(sourceName, srcView)
        var activityFile = ProjectData.collectAllLines("\"" + sourceName + "\"", srcFile)

        // Check if drawer layout exists for this activity
        val srcDrawerName = "_drawer_" + sourceName
        val targetDrawerName = "_drawer_" + targetName
        var drawerData = ""
        var drawerFileData = ""
        if (srcView.contains("@$srcDrawerName")) {
            drawerData = "\n" + ProjectData.collectAllBlocks(srcDrawerName, srcView)
            drawerFileData = ProjectData.collectAllLines("\"" + srcDrawerName + "\"", srcFile)
        }

        if (sourceName != targetName) {
            activityLogic = activityLogic
                .replace(srcJavaFile, targetJavaFile)
                .replace(srcLegacyJava, targetLegacyJava)
                .replace(srcJavaName, targetJavaName)

            activityView = activityView
                .replace("@$sourceName.xml", "@$targetName.xml")
                .replace("@$sourceName-", "@$targetName-")
                .replace("@$sourceName\n", "@$targetName\n")

            if (activityFile.isNotEmpty()) {
                activityFile = activityFile
                    .replace("\"fileName\":\"$sourceName\"", "\"fileName\":\"$targetName\"")
                    .replace("\"fileName\": \"$sourceName\"", "\"fileName\":\"$targetName\"")
            }
            if (drawerData.isNotEmpty()) {
                drawerData = drawerData
                    .replace("@$srcDrawerName.xml", "@$targetDrawerName.xml")
                    .replace("@$srcDrawerName\n", "@$targetDrawerName\n")
            }
            if (drawerFileData.isNotEmpty()) {
                drawerFileData = drawerFileData
                    .replace("\"fileName\":\"$srcDrawerName\"", "\"fileName\":\"$targetDrawerName\"")
                    .replace("\"fileName\": \"$srcDrawerName\"", "\"fileName\":\"$targetDrawerName\"")
            }
        }

        if (activityFile.trim().isEmpty()) {
            val srcBeans = a.a.a.jC.b(sourceProjectID)?.b()
            val bean = srcBeans?.firstOrNull { it.fileName.equals(sourceName, ignoreCase = true) }
            if (bean != null) {
                val clonedBean = ProjectFileBean(bean.fileType, targetName)
                clonedBean.keyboardSetting = bean.keyboardSetting
                clonedBean.orientation = bean.orientation
                clonedBean.options = bean.options
                activityFile = Gson().toJson(clonedBean)
            } else {
                activityFile = "{\"fileName\":\"$targetName\",\"fileType\":0,\"keyboardSetting\":1,\"options\":1,\"orientation\":1}"
            }
        }

        val targetLogicPath = getProjectFilePath(targetProjectID, "logic")
        val targetViewPath = getProjectFilePath(targetProjectID, "view")
        val targetFilePath = getProjectFilePath(targetProjectID, "file")

        val targetLogic = ProjectDecryptor.decryptProjectFile(targetLogicPath) ?: ""
        val targetView = ProjectDecryptor.decryptProjectFile(targetViewPath) ?: ""
        var targetFile = ProjectDecryptor.decryptProjectFile(targetFilePath) ?: ""

        if (targetFile.isEmpty()) {
            val sb = StringBuffer()
            a.a.a.jC.b(targetProjectID)?.a(sb)
            targetFile = sb.toString()
        }

        val finalLogic = targetLogic.trimEnd() + "\n\n" + activityLogic.trim() + "\n"
        var finalView = targetView.trimEnd() + "\n\n" + activityView.trim() + "\n"
        if (drawerData.isNotEmpty()) {
            finalView = finalView.trimEnd() + "\n\n" + drawerData.trim() + "\n"
        }

        var finalFile = targetFile
        if (activityFile.isNotEmpty()) {
            val activityIndex = finalFile.indexOf("@activity")
            if (activityIndex != -1) {
                val nextSection = finalFile.indexOf("@", activityIndex + "@activity".length)
                if (nextSection != -1) {
                    finalFile = finalFile.substring(0, nextSection).trimEnd() + "\n" + activityFile.trim() + "\n" + finalFile.substring(nextSection)
                } else {
                    finalFile = finalFile.trimEnd() + "\n" + activityFile.trim() + "\n"
                }
            } else {
                finalFile = finalFile.trimEnd() + "\n@activity\n" + activityFile.trim() + "\n"
            }
        }
        if (drawerFileData.isNotEmpty()) {
            finalFile = finalFile.trimEnd() + "\n" + drawerFileData.trim() + "\n"
        }

        saveProjectFile(targetProjectID, "logic", finalLogic)
        saveProjectFile(targetProjectID, "view", finalView)
        saveProjectFile(targetProjectID, "file", finalFile)

        try {
            DayDreamProjectSettings.cloneActivitySettings(sourceProjectID, targetProjectID, sourceName, targetName)
        } catch (e: Exception) {
            Log.e(TAG, "importActivity DayDream settings: ", e)
        }

        return true
    }

    @JvmStatic
    fun replaceActivity(sourceProjectID: String, targetProjectID: String, sourceName: String, targetName: String): Boolean {
        val srcLogicPath = getProjectFilePath(sourceProjectID, "logic")
        val srcViewPath = getProjectFilePath(sourceProjectID, "view")

        val srcLogic = ProjectDecryptor.decryptProjectFile(srcLogicPath) ?: ""
        val srcView = ProjectDecryptor.decryptProjectFile(srcViewPath) ?: ""

        if (srcView.isEmpty() && srcLogic.isEmpty()) {
            return false
        }

        val srcJavaName = ProjectFileBean.getActivityName(sourceName)
        val targetJavaName = ProjectFileBean.getActivityName(targetName)
        val srcJavaFile = ProjectFileBean.getJavaName(sourceName)
        val targetJavaFile = ProjectFileBean.getJavaName(targetName)
        val srcLegacyJava = ProjectFileBean.getJavaName(sourceName)
        val targetLegacyJava = ProjectFileBean.getJavaName(targetName)

        var newLogicBlock = ProjectData.collectAllBlocks(srcJavaName, srcLogic)
        var newViewBlock = ProjectData.collectAllBlocks(sourceName, srcView)

        val srcDrawerName = "_drawer_" + sourceName
        val targetDrawerName = "_drawer_" + targetName
        var newDrawerBlock = ""
        if (srcView.contains("@$srcDrawerName")) {
            newDrawerBlock = ProjectData.collectAllBlocks(srcDrawerName, srcView)
        }

        if (sourceName != targetName) {
            newLogicBlock = newLogicBlock
                .replace(srcJavaFile, targetJavaFile)
                .replace(srcLegacyJava, targetLegacyJava)
                .replace(srcJavaName, targetJavaName)

            newViewBlock = newViewBlock
                .replace("@$sourceName.xml", "@$targetName.xml")
                .replace("@$sourceName-", "@$targetName-")
                .replace("@$sourceName\n", "@$targetName\n")

            if (newDrawerBlock.isNotEmpty()) {
                newDrawerBlock = newDrawerBlock
                    .replace("@$srcDrawerName.xml", "@$targetDrawerName.xml")
                    .replace("@$srcDrawerName\n", "@$targetDrawerName\n")
            }
        }

        val targetLogicPath = getProjectFilePath(targetProjectID, "logic")
        val targetViewPath = getProjectFilePath(targetProjectID, "view")

        val targetLogic = ProjectDecryptor.decryptProjectFile(targetLogicPath) ?: ""
        val targetView = ProjectDecryptor.decryptProjectFile(targetViewPath) ?: ""

        val cleanedLogic = ProjectData.removeSections(targetLogic, targetJavaName)
        val finalLogic = cleanedLogic + "\n\n" + newLogicBlock.trim() + "\n"

        var cleanedView = ProjectData.removeSections(targetView, targetName)
        if (newDrawerBlock.isNotEmpty()) {
            cleanedView = ProjectData.removeSections(cleanedView, targetDrawerName)
        }
        var finalView = cleanedView + "\n\n" + newViewBlock.trim() + "\n"
        if (newDrawerBlock.isNotEmpty()) {
            finalView = finalView.trimEnd() + "\n\n" + newDrawerBlock.trim() + "\n"
        }

        saveProjectFile(targetProjectID, "logic", finalLogic)
        saveProjectFile(targetProjectID, "view", finalView)

        try {
            DayDreamProjectSettings.cloneActivitySettings(sourceProjectID, targetProjectID, sourceName, targetName)
        } catch (e: Exception) {
            Log.e(TAG, "replaceActivity DayDream settings: ", e)
        }

        return true
    }
}
