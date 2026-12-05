package extensions.anbui.daydream.project;

import android.util.Log;

import androidx.annotation.NonNull;

import java.util.Map;

import extensions.anbui.daydream.configs.Configs;

public class GetProjectInfo {

    public static String TAG = Configs.universalTAG + "GetProjectInfo";

    @NonNull
    public static String getProjectName(String projectID) {
        Log.i(TAG, "getProjectName: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("my_ws_name") != null) {
            return String.valueOf(map.get("my_ws_name"));
        }
        return projectID != null ? projectID : "";
    }

    @NonNull
    public static String getDateCreated(String projectID) {
        Log.i(TAG, "getDateCreated: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("my_sc_reg_dt") != null) {
            return String.valueOf(map.get("my_sc_reg_dt"));
        }
        return "";
    }

    @NonNull
    public static String getSketchwareVersionCode(String projectID) {
        Log.i(TAG, "getSketchwareVersionCode: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("sketchware_ver") != null) {
            return String.valueOf(map.get("sketchware_ver"));
        }
        return "61";
    }

    public static int getSketchwareVersionCodeInt(String projectID) {
        Log.i(TAG, "getSketchwareVersionCodeInt: " + projectID);
        try {
            return Integer.parseInt(getSketchwareVersionCode(projectID));
        } catch (Exception e) {
            return 61;
        }
    }

    @NonNull
    public static String getAppName(String projectID) {
        Log.i(TAG, "getAppName: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("my_app_name") != null) {
            return String.valueOf(map.get("my_app_name"));
        }
        return projectID != null ? projectID : "";
    }

    @NonNull
    public static String getVersionName(String projectID) {
        Log.i(TAG, "getVersionName: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("sc_ver_name") != null) {
            return String.valueOf(map.get("sc_ver_name"));
        }
        return "1.0";
    }

    @NonNull
    public static String getVersionCode(String projectID) {
        Log.i(TAG, "getVersionCode: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("sc_ver_code") != null) {
            return String.valueOf(map.get("sc_ver_code"));
        }
        return "1";
    }

    @NonNull
    public static String getPackageName(String projectID) {
        Log.i(TAG, "getPackageName: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("my_sc_pkg_name") != null) {
            return String.valueOf(map.get("my_sc_pkg_name"));
        }
        return "";
    }

    public static double getAccentColor(String projectID) {
        Log.i(TAG, "getAccentColor: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("color_accent") != null) {
            Object val = map.get("color_accent");
            if (val instanceof Number) return ((Number) val).doubleValue();
            try { return Double.parseDouble(String.valueOf(val)); } catch (Exception ignored) {}
        }
        return 0;
    }

    public static int getAccentHexColor(String projectID) {
        Log.i(TAG, "getAccentHexColor: " + projectID);
        return (int) getAccentColor(projectID);
    }

    public static double getPrimaryColor(String projectID) {
        Log.i(TAG, "getPrimaryColor: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("color_primary") != null) {
            Object val = map.get("color_primary");
            if (val instanceof Number) return ((Number) val).doubleValue();
            try { return Double.parseDouble(String.valueOf(val)); } catch (Exception ignored) {}
        }
        return 0;
    }

    public static int getPrimaryHexColor(String projectID) {
        Log.i(TAG, "getPrimaryHexColor: " + projectID);
        return (int) getPrimaryColor(projectID);
    }

    public static double getPrimaryDarkColor(String projectID) {
        Log.i(TAG, "getPrimaryDarkColor: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("color_primary_dark") != null) {
            Object val = map.get("color_primary_dark");
            if (val instanceof Number) return ((Number) val).doubleValue();
            try { return Double.parseDouble(String.valueOf(val)); } catch (Exception ignored) {}
        }
        return 0;
    }

    public static int getPrimaryDarkHexColor(String projectID) {
        Log.i(TAG, "getPrimaryDarkHexColor: " + projectID);
        return (int) getPrimaryDarkColor(projectID);
    }

    public static double getControlHighLightColor(String projectID) {
        Log.i(TAG, "getControlHighLightColor: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("color_control_highlight") != null) {
            Object val = map.get("color_control_highlight");
            if (val instanceof Number) return ((Number) val).doubleValue();
            try { return Double.parseDouble(String.valueOf(val)); } catch (Exception ignored) {}
        }
        return 0;
    }

    public static int getControlHighLightHexColor(String projectID) {
        Log.i(TAG, "getControlHighLightHexColor: " + projectID);
        return (int) getControlHighLightColor(projectID);
    }

    public static double getControlNormalColor(String projectID) {
        Log.i(TAG, "getControlNormalColor: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("color_control_normal") != null) {
            Object val = map.get("color_control_normal");
            if (val instanceof Number) return ((Number) val).doubleValue();
            try { return Double.parseDouble(String.valueOf(val)); } catch (Exception ignored) {}
        }
        return 0;
    }

    public static int getControlNormalHexColor(String projectID) {
        Log.i(TAG, "getControlNormalHexColor: " + projectID);
        return (int) getControlNormalColor(projectID);
    }

    public static boolean isCustomIcon(String projectID) {
        Log.i(TAG, "isCustomIcon: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("custom_icon") != null) {
            Object val = map.get("custom_icon");
            if (val instanceof Boolean) return (Boolean) val;
            return Boolean.parseBoolean(String.valueOf(val));
        }
        return false;
    }

    public static boolean isIconAdaptive(String projectID) {
        Log.i(TAG, "isIconAdaptive: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("isIconAdaptive") != null) {
            Object val = map.get("isIconAdaptive");
            if (val instanceof Boolean) return (Boolean) val;
            return Boolean.parseBoolean(String.valueOf(val));
        }
        return false;
    }

    //It can be used for matching.
    public static String getProjectID(String projectID) {
        Log.i(TAG, "getProjectID: " + projectID);
        Map<String, Object> map = ProjectFileInfo.read(projectID);
        if (map != null && map.get("sc_id") != null) {
            return String.valueOf(map.get("sc_id"));
        }
        return projectID != null ? projectID : "";
    }
}
