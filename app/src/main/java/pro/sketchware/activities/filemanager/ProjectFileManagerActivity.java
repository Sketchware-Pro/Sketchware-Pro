package pro.sketchware.activities.filemanager;

import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import a.a.a.lC;
import a.a.a.wq;
import a.a.a.yB;
import dev.pranav.filepicker.FilePickerCallback;
import dev.pranav.filepicker.FilePickerDialogFragment;
import dev.pranav.filepicker.FilePickerOptions;
import dev.pranav.filepicker.SelectionMode;
import mod.hey.studios.code.SrcCodeEditor;
import mod.hey.studios.util.Helper;
import mod.jbk.util.LogUtil;
import pro.sketchware.R;
import pro.sketchware.databinding.ActivityProjectFileManagerBinding;
import pro.sketchware.databinding.BottomsheetFileItemActionsBinding;
import pro.sketchware.databinding.BottomsheetFileManagerFabBinding;
import pro.sketchware.databinding.DialogInputLayoutBinding;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.SketchwareUtil;
import pro.sketchware.utility.UI;

public class ProjectFileManagerActivity extends BaseAppCompatActivity {
    private static final int MENU_REFRESH = 1;
    private static final int MENU_SYNC_GRADLE = 2;

    private static final String[] TEXT_EXTENSIONS = {
            ".java", ".kt", ".kts", ".xml", ".gradle", ".properties", ".pro",
            ".json", ".txt", ".md", ".yml", ".yaml", ".toml", ".sh", ".bat",
            ".html", ".css", ".js", ".ts", ".py", ".c", ".h", ".cpp", ".hpp",
            ".sql", ".csv", ".ini", ".log", ".gitignore", ".cfg", ".conf"
    };

    private ActivityProjectFileManagerBinding binding;
    private FileTreeAdapter adapter;
    private final Set<String> expandedPaths = new HashSet<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private String scId;
    private String projectName = "";
    private boolean isGradleMode = false;
    private File currentRootDir;
    private File selectedTargetDir;
    private String searchQuery = "";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);
        binding = ActivityProjectFileManagerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (!isStoragePermissionGranted()) {
            finish();
            return;
        }

        scId = savedInstanceState != null
                ? savedInstanceState.getString("sc_id")
                : getIntent().getStringExtra("sc_id");
        if (scId == null || scId.isEmpty()) {
            finish();
            return;
        }
        if (savedInstanceState != null) {
            isGradleMode = savedInstanceState.getBoolean("is_gradle_mode", false);
        }

        HashMap<String, Object> metadata = lC.b(scId);
        if (metadata != null) {
            projectName = yB.c(metadata, "my_ws_name");
        }

        UI.addSystemWindowInsetToPadding(binding.appbar, true, true, true, false);
        UI.addSystemWindowInsetToPadding(binding.listFileTree, true, false, true, true);
        UI.addSystemWindowInsetToMargin(binding.fabActions, false, false, true, true);

        Helper.fixFileprovider();

        setupToolbar();
        setupSearchAndSwitch();
        setupTreeListView();
        setupFab();

        applyWorkspaceMode(isGradleMode);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putString("sc_id", scId);
        outState.putBoolean("is_gradle_mode", isGradleMode);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (currentRootDir != null) {
            refreshTree();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void setupToolbar() {
        binding.toolbar.setNavigationOnClickListener(Helper.getBackPressedClickListener(this));
        Menu menu = binding.toolbar.getMenu();
        menu.add(Menu.NONE, MENU_REFRESH, Menu.NONE, R.string.code_mode_refresh)
                .setIcon(R.drawable.ic_mtrl_refresh)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        menu.add(Menu.NONE, MENU_SYNC_GRADLE, MenuItem.NONE, R.string.file_manager_sync_gradle)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);

        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == MENU_REFRESH) {
                refreshTree();
                return true;
            } else if (item.getItemId() == MENU_SYNC_GRADLE) {
                syncGradleDirectory(true);
                return true;
            }
            return false;
        });
    }

    private void setupSearchAndSwitch() {
        binding.switchGradle.setChecked(isGradleMode);
        binding.switchGradle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isGradleMode != isChecked) {
                applyWorkspaceMode(isChecked);
            }
        });

        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString().trim().toLowerCase(Locale.ROOT);
                refreshTree();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.btnResetTarget.setOnClickListener(v -> {
            selectedTargetDir = currentRootDir;
            updateTargetBanner();
            refreshTree();
        });
    }

    private void setupTreeListView() {
        adapter = new FileTreeAdapter(this);
        binding.listFileTree.setAdapter(adapter);

        binding.listFileTree.setOnItemClickListener((parent, view, position, id) -> {
            FileTreeNode node = adapter.getItem(position);
            if (node == null) return;
            if (node.isDirectory) {
                String path = node.file.getAbsolutePath();
                if (expandedPaths.contains(path)) {
                    expandedPaths.remove(path);
                } else {
                    expandedPaths.add(path);
                }
                selectedTargetDir = node.file;
                updateTargetBanner();
                refreshTree();
            } else {
                openFile(node.file);
            }
        });

        binding.listFileTree.setOnItemLongClickListener((parent, view, position, id) -> {
            FileTreeNode node = adapter.getItem(position);
            if (node != null) {
                showItemActionsBottomSheet(node);
            }
            return true;
        });
    }

    private void setupFab() {
        binding.fabActions.setOnClickListener(v -> showFabBottomSheet());
    }

    private void applyWorkspaceMode(boolean gradleMode) {
        isGradleMode = gradleMode;
        currentRootDir = new File(gradleMode ? wq.d(scId) : wq.b(scId));
        if (!currentRootDir.exists()) {
            currentRootDir.mkdirs();
        }
        selectedTargetDir = currentRootDir;
        expandedPaths.clear();
        expandedPaths.add(currentRootDir.getAbsolutePath());

        String modeLabel = getString(gradleMode
                ? R.string.file_manager_mode_gradle
                : R.string.file_manager_mode_sketchware);
        String subtitle = projectName.isEmpty() ? modeLabel : projectName + " · " + modeLabel;
        binding.toolbar.setSubtitle(subtitle);

        updateTargetBanner();
        refreshTree();

        if (gradleMode && !GradleProjectSyncHelper.isGradleProjectInitialized(scId)) {
            syncGradleDirectory(false);
        }
    }

    private void syncGradleDirectory(boolean switchToGradleAfter) {
        binding.progressGradleSync.setVisibility(View.VISIBLE);
        SketchwareUtil.toast(getString(R.string.file_manager_preparing_gradle));
        executor.execute(() -> {
            try {
                GradleProjectSyncHelper.syncGradleProject(this, scId);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    binding.progressGradleSync.setVisibility(View.GONE);
                    SketchwareUtil.toast(getString(R.string.file_manager_gradle_synced));
                    if (switchToGradleAfter && !isGradleMode) {
                        binding.switchGradle.setChecked(true);
                    } else {
                        refreshTree();
                    }
                });
            } catch (Exception e) {
                LogUtil.e("ProjectFileManager", "Failed to sync Gradle folder", e);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    binding.progressGradleSync.setVisibility(View.GONE);
                    SketchwareUtil.toastError(String.valueOf(e.getMessage()));
                });
            }
        });
    }

    private void updateTargetBanner() {
        if (currentRootDir == null) return;
        if (selectedTargetDir == null || !selectedTargetDir.exists()) {
            selectedTargetDir = currentRootDir;
        }
        String rel = getRelativePath(selectedTargetDir);
        String modeName = getString(isGradleMode
                ? R.string.file_manager_mode_gradle
                : R.string.file_manager_mode_sketchware);
        binding.tvTargetFolder.setText(modeName + " · " + rel);
        boolean isRoot = selectedTargetDir.getAbsolutePath().equals(currentRootDir.getAbsolutePath());
        binding.btnResetTarget.setVisibility(isRoot ? View.GONE : View.VISIBLE);
    }

    private void refreshTree() {
        if (currentRootDir == null) return;
        if (!currentRootDir.exists()) {
            currentRootDir.mkdirs();
        }
        if (selectedTargetDir == null || !selectedTargetDir.exists()) {
            selectedTargetDir = currentRootDir;
        }

        List<FileTreeNode> nodes = new ArrayList<>();
        if (searchQuery.isEmpty()) {
            buildTreeNodes(currentRootDir, 0, nodes);
        } else {
            collectSearchMatches(currentRootDir, nodes);
        }

        adapter.setNodes(nodes, selectedTargetDir);
        binding.tvEmpty.setVisibility(nodes.isEmpty() ? View.VISIBLE : View.GONE);
        updateTargetBanner();
    }

    private void buildTreeNodes(File dir, int depth, List<FileTreeNode> out) {
        File[] children = listSortedChildren(dir);
        if (children == null) return;

        for (File child : children) {
            boolean isDir = child.isDirectory();
            boolean isExpanded = isDir && expandedPaths.contains(child.getAbsolutePath());
            File[] grandChildren = isDir ? child.listFiles() : null;
            boolean hasChildren = grandChildren != null && grandChildren.length > 0;
            String subtitle = isDir
                    ? ((grandChildren == null ? 0 : grandChildren.length) + " items")
                    : FileUtil.formatFileSize(child.length(), true);

            out.add(new FileTreeNode(
                    child,
                    depth,
                    isDir,
                    isExpanded,
                    hasChildren,
                    getRelativePath(child),
                    subtitle
            ));

            if (isDir && isExpanded) {
                buildTreeNodes(child, depth + 1, out);
            }
        }
    }

    private void collectSearchMatches(File dir, List<FileTreeNode> out) {
        File[] children = listSortedChildren(dir);
        if (children == null) return;

        for (File child : children) {
            boolean isDir = child.isDirectory();
            String rel = getRelativePath(child);
            if (child.getName().toLowerCase(Locale.ROOT).contains(searchQuery)) {
                out.add(new FileTreeNode(
                        child,
                        0,
                        isDir,
                        false,
                        isDir && child.listFiles() != null && child.listFiles().length > 0,
                        rel,
                        rel + (isDir ? "" : " · " + FileUtil.formatFileSize(child.length(), true))
                ));
            }
            if (isDir) {
                collectSearchMatches(child, out);
            }
        }
    }

    private File[] listSortedChildren(File dir) {
        File[] files = dir.listFiles();
        if (files == null) return null;
        Arrays.sort(files, Comparator
                .comparing((File f) -> !f.isDirectory())
                .thenComparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        return files;
    }

    private String getRelativePath(File file) {
        if (currentRootDir == null) return file.getName();
        String rootPath = currentRootDir.getAbsolutePath();
        String filePath = file.getAbsolutePath();
        if (filePath.equals(rootPath)) {
            return "/";
        }
        if (filePath.startsWith(rootPath + File.separator)) {
            return "/" + filePath.substring(rootPath.length() + 1);
        }
        return file.getName();
    }

    private void showFabBottomSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        BottomsheetFileManagerFabBinding sheetBinding = BottomsheetFileManagerFabBinding.inflate(getLayoutInflater());
        sheet.setContentView(sheetBinding.getRoot());

        File targetDir = selectedTargetDir != null && selectedTargetDir.isDirectory()
                ? selectedTargetDir
                : currentRootDir;
        sheetBinding.tvTargetPath.setText(getString(R.string.file_manager_target_folder, getRelativePath(targetDir)));

        sheetBinding.actionCreateFolder.setOnClickListener(v -> {
            sheet.dismiss();
            showCreateDialog(targetDir, true);
        });
        sheetBinding.actionImportFolder.setOnClickListener(v -> {
            sheet.dismiss();
            showImportFolderPicker(targetDir);
        });
        sheetBinding.actionCreateFile.setOnClickListener(v -> {
            sheet.dismiss();
            showCreateDialog(targetDir, false);
        });
        sheetBinding.actionImportFile.setOnClickListener(v -> {
            sheet.dismiss();
            showImportFilesPicker(targetDir);
        });

        sheet.show();
    }

    private void showItemActionsBottomSheet(FileTreeNode node) {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        BottomsheetFileItemActionsBinding sheetBinding = BottomsheetFileItemActionsBinding.inflate(getLayoutInflater());
        sheet.setContentView(sheetBinding.getRoot());

        sheetBinding.tvItemName.setText(node.file.getName());
        sheetBinding.tvItemPath.setText(node.relativePath);
        sheetBinding.ivItemIcon.setImageResource(node.isDirectory ? R.drawable.ic_mtrl_folder : R.drawable.ic_mtrl_file);

        if (node.isDirectory) {
            sheetBinding.actionSetTarget.setVisibility(View.VISIBLE);
            sheetBinding.actionSetTarget.setOnClickListener(v -> {
                sheet.dismiss();
                selectedTargetDir = node.file;
                expandedPaths.add(node.file.getAbsolutePath());
                refreshTree();
            });
        }

        sheetBinding.actionRename.setOnClickListener(v -> {
            sheet.dismiss();
            showRenameDialog(node.file);
        });

        sheetBinding.actionDelete.setOnClickListener(v -> {
            sheet.dismiss();
            showDeleteDialog(node.file);
        });

        sheet.show();
    }

    private void showCreateDialog(File targetDir, boolean isFolder) {
        DialogInputLayoutBinding dialogBinding = DialogInputLayoutBinding.inflate(getLayoutInflater());
        dialogBinding.textInputLayout.setHint(getString(isFolder
                ? R.string.file_manager_enter_folder_name
                : R.string.file_manager_enter_file_name));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(isFolder ? R.string.file_manager_create_folder : R.string.file_manager_create_file)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.common_word_create, null)
                .create();

        dialog.setOnShowListener(d -> {
            Button positive = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                String name = Helper.getText(dialogBinding.inputText).trim();
                if (!isValidEntryName(name)) {
                    dialogBinding.textInputLayout.setError(getString(R.string.file_manager_invalid_name));
                    return;
                }
                File newFile = new File(targetDir, name);
                if (newFile.exists()) {
                    dialogBinding.textInputLayout.setError(getString(R.string.file_manager_already_exists));
                    return;
                }
                if (isFolder) {
                    if (!newFile.mkdirs()) {
                        SketchwareUtil.toastError(getString(R.string.common_error_unknown));
                        return;
                    }
                    expandedPaths.add(targetDir.getAbsolutePath());
                    expandedPaths.add(newFile.getAbsolutePath());
                    selectedTargetDir = newFile;
                } else {
                    FileUtil.writeFile(newFile.getAbsolutePath(), "");
                    expandedPaths.add(targetDir.getAbsolutePath());
                }
                SketchwareUtil.toast(getString(R.string.file_manager_created_successfully));
                refreshTree();
                dialog.dismiss();
                if (!isFolder && newFile.isFile()) {
                    openFile(newFile);
                }
            });
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
        dialogBinding.inputText.requestFocus();
    }

    private void showImportFolderPicker(File targetDir) {
        FilePickerOptions options = new FilePickerOptions();
        options.setSelectionMode(SelectionMode.BOTH);
        options.setMultipleSelection(false);
        options.setTitle(getString(R.string.file_manager_select_folder_to_import));

        FilePickerCallback callback = new FilePickerCallback() {
            @Override
            public void onFilesSelected(@NotNull List<? extends File> files) {
                List<File> folders = new ArrayList<>();
                for (File f : files) {
                    if (f.isDirectory()) {
                        folders.add(f);
                    }
                }
                if (folders.isEmpty()) {
                    SketchwareUtil.toastError(getString(R.string.file_manager_no_folder_selected));
                    return;
                }
                copyImportedItems(folders, targetDir);
            }
        };

        new FilePickerDialogFragment(options, callback).show(getSupportFragmentManager(), "filePickerFolder");
    }

    private void showImportFilesPicker(File targetDir) {
        FilePickerOptions options = new FilePickerOptions();
        options.setMultipleSelection(true);
        options.setTitle(getString(R.string.file_manager_select_files_to_import));

        FilePickerCallback callback = new FilePickerCallback() {
            @Override
            public void onFilesSelected(@NotNull List<? extends File> files) {
                if (files.isEmpty()) return;
                copyImportedItems(files, targetDir);
            }
        };

        new FilePickerDialogFragment(options, callback).show(getSupportFragmentManager(), "filePickerFiles");
    }

    private void copyImportedItems(List<? extends File> sources, File targetDir) {
        executor.execute(() -> {
            try {
                for (File src : sources) {
                    File dest = new File(targetDir, src.getName());
                    FileUtil.copyDirectory(src, dest);
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    expandedPaths.add(targetDir.getAbsolutePath());
                    SketchwareUtil.toast(getString(R.string.file_manager_imported_successfully));
                    refreshTree();
                });
            } catch (IOException e) {
                LogUtil.e("ProjectFileManager", "Import failed", e);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    SketchwareUtil.toastError(Helper.getResString(R.string.manage_assets_import_file_failed, e.getMessage()));
                });
            }
        });
    }

    private void showRenameDialog(File file) {
        DialogInputLayoutBinding dialogBinding = DialogInputLayoutBinding.inflate(getLayoutInflater());
        dialogBinding.textInputLayout.setHint(getString(R.string.file_manager_enter_new_name));
        dialogBinding.inputText.setText(file.getName());
        dialogBinding.inputText.setSelection(file.getName().length());

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(Helper.getResString(R.string.manage_assets_rename_item_title, file.getName()))
                .setView(dialogBinding.getRoot())
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.file_manager_rename, null)
                .create();

        dialog.setOnShowListener(d -> {
            Button positive = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                String newName = Helper.getText(dialogBinding.inputText).trim();
                if (!isValidEntryName(newName)) {
                    dialogBinding.textInputLayout.setError(getString(R.string.file_manager_invalid_name));
                    return;
                }
                File parentDir = file.getParentFile();
                if (parentDir == null) return;
                File target = new File(parentDir, newName);
                if (target.exists() && !target.getAbsolutePath().equalsIgnoreCase(file.getAbsolutePath())) {
                    dialogBinding.textInputLayout.setError(getString(R.string.file_manager_already_exists));
                    return;
                }
                String oldPath = file.getAbsolutePath();
                if (FileUtil.renameFile(oldPath, target.getAbsolutePath())) {
                    if (expandedPaths.remove(oldPath)) {
                        expandedPaths.add(target.getAbsolutePath());
                    }
                    if (selectedTargetDir != null && selectedTargetDir.getAbsolutePath().equals(oldPath)) {
                        selectedTargetDir = target;
                    }
                    SketchwareUtil.toast(getString(R.string.common_word_renamed_successfully));
                    refreshTree();
                    dialog.dismiss();
                } else {
                    SketchwareUtil.toastError(getString(R.string.common_error_unknown));
                }
            });
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
        dialogBinding.inputText.requestFocus();
    }

    private void showDeleteDialog(File file) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(Helper.getResString(R.string.common_delete_item_title, file.getName()))
                .setMessage(Helper.getResString(file.isDirectory()
                        ? R.string.common_delete_folder_question
                        : R.string.common_delete_file_question)
                        + " " + Helper.getResString(R.string.common_action_cannot_be_undone))
                .setPositiveButton(R.string.file_manager_delete, (dialog, which) -> {
                    String deletedPath = file.getAbsolutePath();
                    FileUtil.deleteFile(deletedPath);
                    expandedPaths.remove(deletedPath);
                    if (selectedTargetDir != null && selectedTargetDir.getAbsolutePath().startsWith(deletedPath)) {
                        selectedTargetDir = currentRootDir;
                    }
                    SketchwareUtil.toast(getString(R.string.common_word_deleted_successfully));
                    refreshTree();
                })
                .setNegativeButton(R.string.common_word_cancel, null)
                .show();
    }

    private boolean isValidEntryName(String name) {
        return !name.isEmpty()
                && !name.equals(".")
                && !name.equals("..")
                && !name.contains("/")
                && !name.contains("\\");
    }

    private void openFile(File file) {
        if (FileUtil.isImageFile(file.getAbsolutePath())) {
            showImagePreviewDialog(file);
            return;
        }
        if (isTextEditableFile(file)) {
            Intent intent = new Intent(getApplicationContext(), SrcCodeEditor.class);
            intent.putExtra("title", file.getName());
            intent.putExtra("content", file.getAbsolutePath());
            intent.putExtra("sc_id", scId);
            if (file.getName().endsWith(".java")) {
                intent.putExtra("java", true);
            } else if (file.getName().endsWith(".xml")) {
                intent.putExtra("xml", true);
            }
            startActivity(intent);
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", file);
            Intent viewIntent = new Intent(Intent.ACTION_VIEW);
            viewIntent.setDataAndType(uri, "*/*");
            viewIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(viewIntent, file.getName()));
        } catch (Exception e) {
            SketchwareUtil.toastError(String.valueOf(e.getMessage()));
        }
    }

    private void showImagePreviewDialog(File file) {
        ImageView preview = new ImageView(this);
        int pad = SketchwareUtil.dpToPx(16);
        preview.setPadding(pad, pad, pad, pad);
        preview.setAdjustViewBounds(true);
        preview.setMaxHeight(SketchwareUtil.dpToPx(320));
        Glide.with(this).load(file).into(preview);

        new MaterialAlertDialogBuilder(this)
                .setTitle(file.getName())
                .setView(preview)
                .setPositiveButton(R.string.common_word_ok, null)
                .show();
    }

    private boolean isTextEditableFile(File file) {
        String lower = file.getName().toLowerCase(Locale.ROOT);
        for (String ext : TEXT_EXTENSIONS) {
            if (lower.endsWith(ext)) return true;
        }
        if (lower.equals("gradlew") || lower.equals("proguard-rules.pro")) {
            return true;
        }
        // Heuristic for small files inside Sketchware data (e.g. view, logic, library, file)
        if (file.length() == 0) return true;
        if (file.length() > 512 * 1024) return false;
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buf = new byte[(int) Math.min(file.length(), 1024)];
            int read = fis.read(buf);
            for (int i = 0; i < read; i++) {
                if (buf[i] == 0) return false;
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
