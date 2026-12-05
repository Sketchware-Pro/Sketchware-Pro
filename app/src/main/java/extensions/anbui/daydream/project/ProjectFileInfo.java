package extensions.anbui.daydream.project;

import android.util.Log;

import java.io.File;
import java.lang.reflect.Type;
import java.util.Map;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;

import a.a.a.wq;
import extensions.anbui.daydream.configs.Configs;
import extensions.anbui.daydream.file.FileUtils;

public class ProjectFileInfo {

    public static String TAG = Configs.universalTAG + "ProjectFileInfo";

    //Read project file and convert data to Map.
    public static Map<String, Object> read(String projectID) {
        if (projectID == null || projectID.trim().isEmpty()) {
            return null;
        }
        String path = wq.getAbsolutePathOf(".sketchware/mysc/list/" + projectID + "/project");
        File file = new File(path);
        if (!file.exists()) {
            String legacyPath = FileUtils.getInternalStorageDir() + Configs.projectInfoFolderDir + projectID + "/project";
            if (new File(legacyPath).exists()) {
                path = legacyPath;
            } else {
                Log.w(TAG, "read: project file not found at " + path + " nor " + legacyPath);
                return null;
            }
        }
        String contentProjectFile = ProjectDecryptor.decryptProjectFile(path);
        if (contentProjectFile == null || contentProjectFile.trim().isEmpty()) {
            return null;
        }
        Gson gson = new Gson();
        Type type = new TypeToken<Map<String, Object>>(){}.getType();
        Log.i(TAG, "read: " + projectID + " " + contentProjectFile);
        try {
            return gson.fromJson(contentProjectFile, type);
        } catch (Exception e) {
            Log.e(TAG, "read json error: ", e);
            return null;
        }
    }
}
