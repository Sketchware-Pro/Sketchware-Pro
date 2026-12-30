package mod.hilal.saif.activities.tools;

import static pro.sketchware.utility.GsonUtils.getGson;

import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceDataStore;
import androidx.preference.PreferenceScreen;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.expressive.filepicker.FilePickerDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.BaseTransientBottomBar;
import com.google.android.material.snackbar.Snackbar;
import com.google.gson.JsonParseException;
import com.topjohnwu.superuser.Shell;

import java.io.File;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import mod.hey.studios.util.Helper;
import mod.jbk.util.LogUtil;
import pro.sketchware.R;
import pro.sketchware.databinding.DialogCreateNewFileLayoutBinding;
import pro.sketchware.databinding.PreferenceActivityBinding;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.SketchwareUtil;

public class ConfigActivity extends BaseAppCompatActivity
        implements PreferenceFragmentCompat.OnPreferenceStartScreenCallback {

    public static final File SETTINGS_FILE = new File(FileUtil.getExternalStorageDir(), ".sketchware/data/settings.json");
    public static final String SETTING_ALWAYS_SHOW_BLOCKS = "always-show-blocks";
    public static final String SETTING_BACKUP_DIRECTORY = "backup-dir";
    public static final String SETTING_ROOT_AUTO_INSTALL_PROJECTS = "root-auto-install-projects";
    public static final String SETTING_ROOT_AUTO_OPEN_AFTER_INSTALLING = "root-auto-open-after-installing";
    public static final String SETTING_BACKUP_FILENAME = "backup-filename";
    public static final String SETTING_SHOW_BUILT_IN_BLOCKS = "built-in-blocks";
    public static final String SETTING_SHOW_EVERY_SINGLE_BLOCK = "show-every-single-block";
    public static final String SETTING_USE_NEW_VERSION_CONTROL = "use-new-version-control";
    public static final String SETTING_USE_ASD_HIGHLIGHTER = "use-asd-highlighter";
    public static final String SETTING_CRITICAL_UPDATE_REMINDER = "critical-update-reminder";
    public static final String SETTING_BACKGROUND_BUILDING = "background-building";
    public static final String SETTING_BLOCKMANAGER_DIRECTORY_PALETTE_FILE_PATH = "palletteDir";
    public static final String SETTING_BLOCKMANAGER_DIRECTORY_BLOCK_FILE_PATH = "blockDir";
    public static final String SETTING_FILE_PICKER_PERSIST = "file-picker-persist";
    public static final String SETTING_FILE_PICKER_REMEMBER_DIR = "file-picker-remember-dir";
    public static final String SETTING_FILE_PICKER_LAYOUT_STYLE = "file-picker-layout-style";
    public static final String SETTING_FILE_PICKER_SORT_BY = "file-picker-sort-by";
    public static final String SETTING_FILE_PICKER_SHOW_SORT = "file-picker-show-sort";
    public static final String SETTING_FILE_PICKER_SEARCH = "file-picker-search";
    public static final String SETTING_FILE_PICKER_ACTION_BAR = "file-picker-action-bar";
    public static final String SETTING_FILE_PICKER_FOLDERS_FIRST = "file-picker-folders-first";
    public static final String SETTING_FILE_PICKER_SHOW_HIDDEN = "file-picker-show-hidden";

    public static String getBackupPath() {
        return DataStore.getInstance().getString(SETTING_BACKUP_DIRECTORY, "/.sketchware/backups/");
    }

    public static String getStringSettingValueOrSetAndGet(String settingKey, String toReturnAndSetIfNotFound) {
        var dataStore = DataStore.getInstance();
        Map<String, Object> settings = dataStore.getSettings();

        Object value = settings.get(settingKey);
        if (value instanceof String s) {
            return s;
        } else {
            dataStore.putString(settingKey, toReturnAndSetIfNotFound);
            dataStore.persist();

            return toReturnAndSetIfNotFound;
        }
    }

    public static String getBackupFileName() {
        return DataStore.getInstance().getString(SETTING_BACKUP_FILENAME, "$projectName v$versionName ($pkgName, $versionCode) $time(yyyy-MM-dd'T'HHmmss)");
    }

    public static boolean isSettingEnabled(String keyName) {
        return DataStore.getInstance().getBoolean(keyName, false);
    }

    public static void setSetting(String key, Object value) {
        var dataStore = DataStore.getInstance();
        if (value instanceof String s) {
            dataStore.putString(key, s);
        } else if (value instanceof Boolean b) {
            dataStore.putBoolean(key, b);
        } else {
            throw new IllegalArgumentException("Unhandled data type " + value.getClass());
        }
        dataStore.persist();
    }

    @NonNull
    private static HashMap<String, Object> readSettings() {
        HashMap<String, Object> settings;

        if (SETTINGS_FILE.exists()) {
            Exception toLog;

            try {
                settings = getGson().fromJson(FileUtil.readFile(SETTINGS_FILE.getAbsolutePath()), Helper.TYPE_MAP);

                if (settings != null) {
                    return settings;
                }

                toLog = new NullPointerException("settings == null");
                // fall-through to shared error handler
            } catch (JsonParseException e) {
                toLog = e;
                // fall-through to shared error handler
            }

            SketchwareUtil.toastError(Helper.getResString(R.string.config_couldnt_parse_app_settings));
            LogUtil.e("ConfigActivity", "Failed to parse App Settings.", toLog);
        }
        settings = new HashMap<>();
        restoreDefaultSettings(settings);

        return settings;
    }

    private static void restoreDefaultSettings(HashMap<String, Object> settings) {
        settings.clear();

        List<String> keys = Arrays.asList(SETTING_ALWAYS_SHOW_BLOCKS,
                SETTING_BACKUP_DIRECTORY,
                SETTING_ROOT_AUTO_INSTALL_PROJECTS,
                SETTING_ROOT_AUTO_OPEN_AFTER_INSTALLING,
                SETTING_SHOW_BUILT_IN_BLOCKS,
                SETTING_SHOW_EVERY_SINGLE_BLOCK,
                SETTING_USE_NEW_VERSION_CONTROL,
                SETTING_USE_ASD_HIGHLIGHTER,
                SETTING_BACKGROUND_BUILDING,
                SETTING_BLOCKMANAGER_DIRECTORY_PALETTE_FILE_PATH,
                SETTING_BLOCKMANAGER_DIRECTORY_BLOCK_FILE_PATH,
                SETTING_FILE_PICKER_PERSIST, SETTING_FILE_PICKER_REMEMBER_DIR,
                SETTING_FILE_PICKER_LAYOUT_STYLE, SETTING_FILE_PICKER_SORT_BY,
                SETTING_FILE_PICKER_SHOW_SORT, SETTING_FILE_PICKER_SEARCH,
                SETTING_FILE_PICKER_ACTION_BAR, SETTING_FILE_PICKER_FOLDERS_FIRST,
                SETTING_FILE_PICKER_SHOW_HIDDEN);

        for (String key : keys) {
            settings.put(key, getDefaultValue(key));
        }
        FileUtil.writeFile(SETTINGS_FILE.getAbsolutePath(), getGson().toJson(settings));
    }

    public static Object getDefaultValue(String key) {
        return switch (key) {
            case SETTING_ALWAYS_SHOW_BLOCKS, SETTING_FILE_PICKER_PERSIST,
                 SETTING_FILE_PICKER_REMEMBER_DIR,
                 SETTING_ROOT_AUTO_INSTALL_PROJECTS, SETTING_SHOW_BUILT_IN_BLOCKS,
                 SETTING_SHOW_EVERY_SINGLE_BLOCK, SETTING_USE_NEW_VERSION_CONTROL,
                 SETTING_USE_ASD_HIGHLIGHTER,
                 SETTING_BACKGROUND_BUILDING -> false;
            case SETTING_BACKUP_DIRECTORY -> "/.sketchware/backups/";
            case SETTING_ROOT_AUTO_OPEN_AFTER_INSTALLING -> true;
            case SETTING_FILE_PICKER_ACTION_BAR,
                 SETTING_FILE_PICKER_SHOW_SORT, SETTING_FILE_PICKER_SEARCH,
                 SETTING_FILE_PICKER_FOLDERS_FIRST, SETTING_FILE_PICKER_SHOW_HIDDEN -> true;
            case SETTING_FILE_PICKER_LAYOUT_STYLE -> "LIST";
            case SETTING_FILE_PICKER_SORT_BY -> "DATE_MODIFIED_DESC";
            case SETTING_BLOCKMANAGER_DIRECTORY_PALETTE_FILE_PATH ->
                    "/.sketchware/resources/block/My Block/palette.json";
            case SETTING_BLOCKMANAGER_DIRECTORY_BLOCK_FILE_PATH ->
                    "/.sketchware/resources/block/My Block/block.json";
            default -> throw new IllegalArgumentException("Unknown key '" + key + "'!");
        };
    }

    @Override
    public boolean onPreferenceStartScreen(PreferenceFragmentCompat caller, PreferenceScreen preference) {
        PreferenceFragment fragment = new PreferenceFragment();
        Bundle args = new Bundle();
        args.putString(PreferenceFragmentCompat.ARG_PREFERENCE_ROOT, preference.getKey());
        fragment.setArguments(args);
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
        return true;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);
        var binding = PreferenceActivityBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Runnable updateTitle = () -> {
            boolean inSubScreen = getSupportFragmentManager().getBackStackEntryCount() > 0;
            binding.topAppBar.setTitle(inSubScreen
                    ? R.string.pref_file_picker_title
                    : R.string.common_word_app_settings);
        };
        updateTitle.run();
        binding.topAppBar.setNavigationOnClickListener(v -> {
            if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                getSupportFragmentManager().popBackStack();
            } else {
                getOnBackPressedDispatcher().onBackPressed();
            }
        });
        getSupportFragmentManager().addOnBackStackChangedListener(updateTitle::run);
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(binding.fragmentContainer.getId(), new PreferenceFragment())
                    .commit();
        }

        {
            View view1 = binding.appBarLayout;
            int left = view1.getPaddingLeft();
            int top = view1.getPaddingTop();
            int right = view1.getPaddingRight();
            int bottom = view1.getPaddingBottom();

            ViewCompat.setOnApplyWindowInsetsListener(view1, (v, i) -> {
                Insets insets = i.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                v.setPadding(left + insets.left, top + insets.top, right + insets.right, bottom);
                return i;
            });
        }

        {
            View view1 = binding.fragmentContainer;
            int left = view1.getPaddingLeft();
            int top = view1.getPaddingTop();
            int right = view1.getPaddingRight();
            int bottom = view1.getPaddingBottom();

            ViewCompat.setOnApplyWindowInsetsListener(view1, (v, i) -> {
                Insets insets = i.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                v.setPadding(left + insets.left, top, right + insets.right, bottom + insets.bottom);
                return i;
            });
        }
    }

    public static class PreferenceFragment extends PreferenceFragmentCompat {
        private DataStore dataStore;

        @Override
        public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
            dataStore = DataStore.getInstance();
            getPreferenceManager().setPreferenceDataStore(dataStore);
            setPreferencesFromResource(R.xml.preferences_config_activity, rootKey);
            applyFilePickerDependency();
            Preference backupDir = findPreference("backup-dir");
            if (backupDir == null) return;
            backupDir.setOnPreferenceClickListener(preference -> {
                DialogCreateNewFileLayoutBinding binding = DialogCreateNewFileLayoutBinding.inflate(getLayoutInflater());
                binding.inputText.setText(getBackupPath());
                binding.chipGroupTypes.setVisibility(View.GONE);
                AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                        .setView(binding.getRoot())
                        .setTitle(R.string.common_word_backup_directory)
                        .setMessage(R.string.config_backup_directory_message)
                        .setNegativeButton(R.string.common_word_cancel, null)
                        .setPositiveButton(R.string.common_word_save, null)
                        .create();

                dialog.setOnShowListener(dialogInterface -> {
                    dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setOnClickListener(
                            Helper.getDialogDismissListener(dialogInterface));
                    Button positiveButton = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
                    positiveButton.setOnClickListener(view -> {
                        getDataStore().putString(SETTING_BACKUP_DIRECTORY, Helper.getText(binding.inputText));
                        dialog.dismiss();
                    });

                    dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
                    binding.inputText.requestFocus();
                });
                dialog.show();
                return true;
            });

            SwitchPreferenceCompat installWithRoot = findPreference("root-auto-install-projects");
            if (installWithRoot == null) return;
            installWithRoot.setOnPreferenceClickListener(preference -> {
                if (installWithRoot.isChecked()) {
                    Shell.getShell(shell -> {
                        if (!shell.isRoot()) {
                            View view = getView();
                            if (view != null) {
                                Snackbar.make(view, R.string.config_couldnt_acquire_root, BaseTransientBottomBar.LENGTH_SHORT).show();
                            }
                            installWithRoot.setChecked(false);
                        }
                    });
                }
                return true;
            });

            SwitchPreferenceCompat backgroundBuilding = findPreference(SETTING_BACKGROUND_BUILDING);
            if (backgroundBuilding == null) return;
            backgroundBuilding.setOnPreferenceChangeListener((preference, newValue) -> {
                boolean enabled = Boolean.TRUE.equals(newValue);
                if (enabled && !Settings.canDrawOverlays(requireContext())) {
                    new MaterialAlertDialogBuilder(requireContext())
                            .setTitle(R.string.config_overlay_permission_title)
                            .setMessage(R.string.config_overlay_permission_message)
                            .setPositiveButton(R.string.common_word_settings, (dialog, which) -> {
                                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:" + requireContext().getPackageName()));
                                startActivity(intent);
                            })
                            .setNegativeButton(R.string.common_word_cancel, (dialog, which) -> {
                                backgroundBuilding.setChecked(false);
                                getDataStore().putBoolean(SETTING_BACKGROUND_BUILDING, false);
                            })
                            .setOnCancelListener(dialog -> {
                                backgroundBuilding.setChecked(false);
                                getDataStore().putBoolean(SETTING_BACKGROUND_BUILDING, false);
                            })
                            .show();
                }
                getDataStore().putBoolean(SETTING_BACKGROUND_BUILDING, enabled);
                return true;
            });

            Preference backupFilename = findPreference("backup-filename");
            if (backupFilename == null) return;
            backupFilename.setOnPreferenceClickListener(preference -> {
                DialogCreateNewFileLayoutBinding binding = DialogCreateNewFileLayoutBinding.inflate(getLayoutInflater());
                binding.chipGroupTypes.setVisibility(View.GONE);
                binding.inputText.setText(getBackupFileName());

                AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                        .setView(binding.getRoot())
                        .setTitle(R.string.pref_backup_filename_format)
                        .setMessage(R.string.config_backup_filename_format_message)
                        .setNegativeButton(R.string.common_word_cancel, null)
                        .setPositiveButton(R.string.common_word_save, null)
                        .setNeutralButton(R.string.common_word_reset, (dialogInterface, which) -> {
                            getDataStore().putString(SETTING_BACKUP_FILENAME, null);
                            Snackbar.make(requireView(), R.string.config_reset_to_default_complete, BaseTransientBottomBar.LENGTH_SHORT).show();
                        })
                        .create();

                dialog.setOnShowListener(dialogInterface -> {
                    dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setOnClickListener(
                            Helper.getDialogDismissListener(dialog));
                    Button positiveButton = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
                    positiveButton.setOnClickListener(view -> {
                        getDataStore().putString(SETTING_BACKUP_FILENAME, Helper.getText(binding.inputText));
                        dialog.dismiss();
                    });
                    dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
                    binding.inputText.requestFocus();
                });
                dialog.show();
                return true;
            });
        }

        @Override
        public void onDisplayPreferenceDialog(@NonNull Preference preference) {
            if (preference instanceof ListPreference) {
                String tag = "androidx.preference.PreferenceFragment.DIALOG";
                if (getParentFragmentManager().findFragmentByTag(tag) != null) {
                    return;
                }
                MaterialListPreferenceDialogFragment fragment =
                        MaterialListPreferenceDialogFragment.newInstance(preference.getKey());
                fragment.setTargetFragment(this, 0);
                fragment.show(getParentFragmentManager(), tag);
                return;
            }
            super.onDisplayPreferenceDialog(preference);
        }

        private void applyFilePickerDependency() {
            SwitchPreferenceCompat actionBar = findPreference(SETTING_FILE_PICKER_ACTION_BAR);
            SwitchPreferenceCompat showSort = findPreference(SETTING_FILE_PICKER_SHOW_SORT);
            Preference search = findPreference(SETTING_FILE_PICKER_SEARCH);
            Preference sortBy = findPreference(SETTING_FILE_PICKER_SORT_BY);
            SwitchPreferenceCompat persist = findPreference(SETTING_FILE_PICKER_PERSIST);
            Preference layoutStyle = findPreference(SETTING_FILE_PICKER_LAYOUT_STYLE);
            if (actionBar == null || showSort == null || search == null || sortBy == null) {
                return;
            }

            updateFilePickerVisibility(search, showSort, sortBy, actionBar.isChecked(), showSort.isChecked());

            actionBar.setOnPreferenceChangeListener((preference, newValue) -> {
                updateFilePickerVisibility(search, showSort, sortBy, Boolean.TRUE.equals(newValue), showSort.isChecked());
                return true;
            });
            showSort.setOnPreferenceChangeListener((preference, newValue) -> {
                updateFilePickerVisibility(search, showSort, sortBy, actionBar.isChecked(), Boolean.TRUE.equals(newValue));
                return true;
            });
            // App Settings layout/sort are the defaults passed into every picker. When persisting
            // in-picker choices is enabled, changing these here must take effect instead of being
            // overridden by stale values saved from the picker.
            if (layoutStyle instanceof ListPreference layoutPref) {
                layoutPref.setOnPreferenceChangeListener((preference, newValue) -> {
                    if (!Objects.equals(layoutPref.getValue(), newValue)) {
                        FilePickerDialogFragment.clearPersistedPreferences(requireContext());
                    }
                    return true;
                });
            }
            if (sortBy instanceof ListPreference sortPref) {
                sortPref.setOnPreferenceChangeListener((preference, newValue) -> {
                    if (!Objects.equals(sortPref.getValue(), newValue)) {
                        FilePickerDialogFragment.clearPersistedPreferences(requireContext());
                    }
                    return true;
                });
            }
            if (persist != null) {
                persist.setOnPreferenceChangeListener((preference, newValue) -> {
                    if (!Boolean.TRUE.equals(newValue)) {
                        FilePickerDialogFragment.clearPersistedPreferences(requireContext());
                    }
                    return true;
                });
            }
        }

        private static void updateFilePickerVisibility(
                Preference search,
                Preference showSort,
                Preference sortBy,
                boolean actionBarVisible,
                boolean showSortVisible) {
            search.setVisible(actionBarVisible);
            showSort.setVisible(actionBarVisible);
            sortBy.setVisible(showSortVisible);
        }

        @Override
        public void onResume() {
            super.onResume();
            SwitchPreferenceCompat backgroundBuilding = findPreference(SETTING_BACKGROUND_BUILDING);
            if (backgroundBuilding != null && backgroundBuilding.isChecked()) {
                if (!Settings.canDrawOverlays(requireContext())) {
                    backgroundBuilding.setChecked(false);
                    getDataStore().putBoolean(SETTING_BACKGROUND_BUILDING, false);
                }
            }
        }

        public DataStore getDataStore() {
            return dataStore;
        }
    }

    /**
     * An in-memory caching store for settings listed in {@link ConfigActivity}.
     * Persists to {@link #SETTINGS_FILE}.
     *
     * @see #persist()
     */
    public static class DataStore extends PreferenceDataStore {
        private static DataStore INSTANCE;
        private final Map<String, Object> settings;

        private DataStore() {
            settings = readSettings();
        }

        public static DataStore getInstance() {
            return INSTANCE == null ? (INSTANCE = new DataStore()) : INSTANCE;
        }

        private Map<String, Object> getSettings() {
            return settings;
        }

        /**
         * Blocking method that writes its data to {@link #SETTINGS_FILE}. Should be called manually,
         * since there's no automatic persist. Meaning, every write, unless they are in batches.
         */
        public void persist() {
            FileUtil.writeFile(SETTINGS_FILE.getAbsolutePath(), getGson().toJson(settings));
        }

        @Override
        public void putString(String key, @Nullable String value) {
            if (value == null) {
                settings.remove(key);
            } else {
                settings.put(key, value);
            }
            persist();
        }

        @Nullable
        @Override
        public String getString(String key, @Nullable String defValue) {
            var value = settings.get(key);
            if (value instanceof String s) {
                return s;
            }
            return defValue;
        }

        @Override
        public void putBoolean(String key, boolean value) {
            settings.put(key, value);
            persist();
        }

        @Override
        public boolean getBoolean(String key, boolean defValue) {
            var value = settings.get(key);
            if (value instanceof Boolean b) {
                return b;
            }
            return defValue;
        }
    }
}
