package pro.sketchware.utility;

import com.expressive.filepicker.FilePickerOptions;

import mod.hilal.saif.activities.tools.ConfigActivity;

/**
 * Applies the IDE-wide file picker preferences to a newly created options instance.
 */
public final class FilePickerPreferences {

    private FilePickerPreferences() {
    }

    public static FilePickerOptions apply(FilePickerOptions options) {
        return apply(options, null);
    }

    public static FilePickerOptions apply(FilePickerOptions options, String preferenceKey) {
        ConfigActivity.DataStore store = ConfigActivity.DataStore.getInstance();
        options.setPersistPreferences(store.getBoolean(ConfigActivity.SETTING_FILE_PICKER_PERSIST, false));
        options.setRememberLastDirectory(store.getBoolean(ConfigActivity.SETTING_FILE_PICKER_REMEMBER_DIR, false));
        options.setShowSortOption(store.getBoolean(ConfigActivity.SETTING_FILE_PICKER_SHOW_SORT, true));
        options.setSearchEnabled(store.getBoolean(ConfigActivity.SETTING_FILE_PICKER_SEARCH, true));
        options.setShowActionBar(store.getBoolean(ConfigActivity.SETTING_FILE_PICKER_ACTION_BAR, true));
        options.setFoldersFirst(store.getBoolean(ConfigActivity.SETTING_FILE_PICKER_FOLDERS_FIRST, true));
        options.setShowHiddenFiles(store.getBoolean(ConfigActivity.SETTING_FILE_PICKER_SHOW_HIDDEN, true));
        try {
            options.setLayoutStyle(FilePickerOptions.LayoutStyle.valueOf(
                    store.getString(ConfigActivity.SETTING_FILE_PICKER_LAYOUT_STYLE, "LIST")));
        } catch (IllegalArgumentException ignored) {
        }
        try {
            options.setSortBy(FilePickerOptions.SortBy.valueOf(
                    store.getString(ConfigActivity.SETTING_FILE_PICKER_SORT_BY, "DATE_MODIFIED_DESC")));
        } catch (IllegalArgumentException ignored) {
        }
        options.setPreferenceKey(preferenceKey);
        return options;
    }
}
