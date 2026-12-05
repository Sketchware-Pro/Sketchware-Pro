package extensions.anbui.daydream.project;

import android.util.Log;

import java.io.File;
import java.util.Map;
import java.util.Objects;

import a.a.a.iC;
import a.a.a.jC;
import a.a.a.wq;
import extensions.anbui.daydream.configs.Configs;
import extensions.anbui.daydream.file.FileUtils;

public class ProjectLibrary {

    public static String TAG = Configs.universalTAG + "ProjectLibrary";

    public static String resolveProjectId(String projectID) {
        if (projectID != null && !projectID.isEmpty()) return projectID;
        if (Configs.currentProjectID != null && !Configs.currentProjectID.isEmpty()) return Configs.currentProjectID;
        String trackerId = DRProjectTracker.getCurrentprojectID();
        if (trackerId != null && !trackerId.isEmpty()) return trackerId;
        String modTrackerId = mod.hey.studios.project.ProjectTracker.SC_ID;
        if (modTrackerId != null && !modTrackerId.isEmpty()) return modTrackerId;
        return "";
    }

    public static boolean isEnabledFirebase(String projectID) {
        Log.i(TAG, "isEnabledFirebase: " + projectID);
        String targetId = resolveProjectId(projectID);
        if (!targetId.isEmpty()) {
            try {
                iC libraryManager = jC.c(targetId);
                if (libraryManager != null && libraryManager.d() != null) {
                    if (libraryManager.d().isEnabled()) return true;
                }
            } catch (Exception e) {
                Log.w(TAG, "Failed to get firebase library state from jC: " + e.getMessage());
            }
            Map<String, Object> map = getFirebaseSettingsData(targetId);
            if (map != null && Objects.equals(map.get("useYn"), "Y")) {
                return true;
            }
        }
        return false;
    }

    public static boolean isEnabledAppCompat(String projectID) {
        Log.i(TAG, "isEnabledAppCompat: " + projectID);
        String targetId = resolveProjectId(projectID);
        if (!targetId.isEmpty()) {
            try {
                iC libraryManager = jC.c(targetId);
                if (libraryManager != null && libraryManager.c() != null) {
                    if (libraryManager.c().isEnabled()) return true;
                }
            } catch (Exception e) {
                Log.w(TAG, "Failed to get compat library state from jC: " + e.getMessage());
            }

            Map<String, Object> map = getAppCompatSettingsData(targetId);
            if (map != null && Objects.equals(map.get("useYn"), "Y")) {
                return true;
            }

            try {
                String templateVal = new mod.hey.studios.project.ProjectSettings(targetId).getValue(mod.hey.studios.project.ProjectSettings.SETTING_PROJECT_TEMPLATE, "");
                if (!templateVal.isEmpty() && !"0".equals(templateVal)) {
                    return true;
                }
            } catch (Exception ignored) {}
        }
        return false;
    }

    public static boolean isEnabledAdmob(String projectID) {
        Log.i(TAG, "isEnabledAdmob: " + projectID);
        String targetId = resolveProjectId(projectID);
        if (!targetId.isEmpty()) {
            try {
                iC libraryManager = jC.c(targetId);
                if (libraryManager != null && libraryManager.b() != null) {
                    if (libraryManager.b().isEnabled()) return true;
                }
            } catch (Exception e) {
                Log.w(TAG, "Failed to get admob library state from jC: " + e.getMessage());
            }
            Map<String, Object> map = getAdmobSettingsData(targetId);
            if (map != null && Objects.equals(map.get("useYn"), "Y")) {
                return true;
            }
        }
        return false;
    }

    public static boolean isEnabledGoogleMap(String projectID) {
        Log.i(TAG, "isEnabledGoogleMap: " + projectID);
        String targetId = resolveProjectId(projectID);
        if (!targetId.isEmpty()) {
            try {
                iC libraryManager = jC.c(targetId);
                if (libraryManager != null && libraryManager.e() != null) {
                    if (libraryManager.e().isEnabled()) return true;
                }
            } catch (Exception e) {
                Log.w(TAG, "Failed to get googleMap library state from jC: " + e.getMessage());
            }
            Map<String, Object> map = getGoogleMapSettingsData(targetId);
            if (map != null && Objects.equals(map.get("useYn"), "Y")) {
                return true;
            }
        }
        return false;
    }

    public static Map<String, Object> getFirebaseSettingsData(String projectID) {
        Log.i(TAG, "getFirebaseSettingsData: " + projectID);
        return readLibraryData(projectID, "@firebaseDB");
    }

    public static Map<String, Object> getAppCompatSettingsData(String projectID) {
        Log.i(TAG, "getAppCompatSettingsData: " + projectID);
        return readLibraryData(projectID, "@compat");
    }

    public static Map<String, Object> getAdmobSettingsData(String projectID) {
        Log.i(TAG, "getAdmobSettingsData: " + projectID);
        return readLibraryData(projectID, "@admob");
    }

    public static Map<String, Object> getGoogleMapSettingsData(String projectID) {
        Log.i(TAG, "getGoogleMapSettingsData: " + projectID);
        return readLibraryData(projectID, "@googleMap");
    }

    public static Map<String, Object> readLibraryData(String projectID, String dataType) {
        String contentProjectFile = "";
        try {
            String bakPath = wq.a(projectID) + File.separator + "library";
            File bakFile = new File(bakPath);
            if (bakFile.exists()) {
                contentProjectFile = ProjectDecryptor.decryptProjectFile(bakPath);
            }
            if (contentProjectFile.isEmpty()) {
                String dataPath = wq.b(projectID) + File.separator + "library";
                File dataFile = new File(dataPath);
                if (dataFile.exists()) {
                    contentProjectFile = ProjectDecryptor.decryptProjectFile(dataPath);
                }
            }
            if (contentProjectFile.isEmpty()) {
                contentProjectFile = ProjectDecryptor.decryptProjectFile(FileUtils.getInternalStorageDir() + Configs.projectDataFolderDir + projectID + "/library");
            }
        } catch (Exception e) {
            Log.e(TAG, "readLibraryData error: ", e);
        }
        Log.i(TAG, "readLibraryData: " + projectID + dataType + contentProjectFile);
        return ProjectData.readFirstLineDataWithDataTypeToMap(dataType, contentProjectFile);
    }
}
