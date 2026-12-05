package extensions.anbui.daydream.settings

import android.content.Context

object DRSettings {
    private const val PREF_NAME = "daydream_settings"
    private const val KEY_IS_FIRST_SETUP = "drIsFirstSetup"
    private const val KEY_IS_USE_BACKUP_TOOL = "drUseBackupTool"
    private const val KEY_IS_AUTO_CLEAN_UP_AFTER_BUILD = "isAutoCleanUpAfterBuild"

    fun interface BooleanCallback {
        fun onResult(value: Boolean)
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    @JvmStatic
    fun getIsFirstSetup(context: Context, callback: BooleanCallback) {
        callback.onResult(prefs(context).getBoolean(KEY_IS_FIRST_SETUP, true))
    }

    @JvmStatic
    fun setIsFirstSetup(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_IS_FIRST_SETUP, value).apply()
    }

    @JvmStatic
    fun getUseBackupTool(context: Context, callback: BooleanCallback) {
        callback.onResult(prefs(context).getBoolean(KEY_IS_USE_BACKUP_TOOL, true))
    }

    @JvmStatic
    fun setUseBackupTool(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_IS_USE_BACKUP_TOOL, value).apply()
    }

    @JvmStatic
    fun getAutoCleanUpAfterBuild(context: Context, callback: BooleanCallback) {
        callback.onResult(prefs(context).getBoolean(KEY_IS_AUTO_CLEAN_UP_AFTER_BUILD, true))
    }

    @JvmStatic
    fun setAutoCleanUpAfterBuild(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_IS_AUTO_CLEAN_UP_AFTER_BUILD, value).apply()
    }
}
