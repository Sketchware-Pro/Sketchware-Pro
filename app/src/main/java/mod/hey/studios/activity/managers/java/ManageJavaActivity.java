package mod.hey.studios.activity.managers.java;

import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.PopupMenu;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.Gson;


import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.expressive.filepicker.callbacks.FilePickerCallback;
import com.expressive.filepicker.FilePickerDialogFragment;
import com.expressive.filepicker.FilePickerOptions;
import pro.sketchware.utility.FilePickerPreferences;
import mod.hey.studios.code.SrcCodeEditor;
import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.databinding.DialogCreateNewFileLayoutBinding;
import pro.sketchware.databinding.DialogInputLayoutBinding;
import pro.sketchware.databinding.ManageFileBinding;
import pro.sketchware.databinding.ManageJavaItemHsBinding;
import pro.sketchware.utility.FilePathUtil;
import pro.sketchware.utility.FileResConfig;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.SketchwareUtil;

public class ManageJavaActivity extends BaseAppCompatActivity {

    // works for both Java & Kotlin files
    private static final String PACKAGE_DECL_REGEX = "package (.*?);?\\n";

    private static final String ACTIVITY_TEMPLATE = """
            package %s;
            
            import android.app.Activity;
            import android.os.Bundle;
            
            public class %s extends Activity {
            
                @Override
                protected void onCreate(Bundle savedInstanceState) {
                    super.onCreate(savedInstanceState);
                }
            }
            """;

    private static final String CLASS_TEMPLATE = """
            package %s;
            
            public class %s {
               \s
            }
            """;

    private static final String KT_ACTIVITY_TEMPLATE = """
            package %s
            
            import android.app.Activity
            import android.os.Bundle
            
            class %s : Activity() {
            
                override fun onCreate(savedInstanceState: Bundle?) {
                    super.onCreate(savedInstanceState)
                }
            }
            """;

    private static final String KT_CLASS_TEMPLATE = """
            package %s
            
            class %s {
               \s
            }
            """;

    private final ArrayList<String> currentTree = new ArrayList<>();
    ManageFileBinding binding;
    private String current_path;
    private FilePathUtil fpu;
    private FileResConfig frc;
    private String sc_id;
    private FilesAdapter filesAdapter;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);
        binding = ManageFileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sc_id = getIntent().getStringExtra("sc_id");
        Helper.fixFileprovider();
        setupUI();
        frc = new FileResConfig(sc_id);
        fpu = new FilePathUtil();
        current_path = Uri.parse(fpu.getPathJava(sc_id)).getPath();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (Objects.equals(Uri.parse(current_path).getPath(), Uri.parse(fpu.getPathJava(sc_id)).getPath())) {
                    finish();
                } else {
                    current_path = current_path.substring(0, current_path.lastIndexOf("/"));
                    refresh();
                }
            }
        });

        refresh();
    }

    private void setupUI() {
        binding.topAppBar.setNavigationOnClickListener(Helper.getBackPressedClickListener(this));
        binding.topAppBar.setTitle(R.string.text_title_menu_java);
        binding.showOptionsButton.setOnClickListener(view -> hideShowOptionsButton(false));
        binding.closeButton.setOnClickListener(view -> hideShowOptionsButton(true));
        binding.createNewButton.setOnClickListener(v -> {
            showCreateDialog();
            hideShowOptionsButton(true);
        });
        binding.importNewButton.setOnClickListener(v -> {
            showImportDialog();
            hideShowOptionsButton(true);
        });
        binding.getRoot().setOnClickListener(v -> hideShowOptionsButton(true));
        GestureDetector tapDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapUp(@NonNull MotionEvent e) {
                return true;
            }
        });
        binding.filesListRecyclerView.addOnItemTouchListener(new RecyclerView.SimpleOnItemTouchListener() {
            @Override
            public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
                if (binding.optionsLayout.getAlpha() > 0f
                        && rv.findChildViewUnder(e.getX(), e.getY()) == null
                        && tapDetector.onTouchEvent(e)) {
                    hideShowOptionsButton(true);
                }
                return false;
            }
        });

    }

    private void hideShowOptionsButton(boolean isHide) {
        binding.optionsLayout.animate().translationY(isHide ? 300 : 0).alpha(isHide ? 0 : 1).setInterpolator(new OvershootInterpolator());

        binding.showOptionsButton.animate().translationY(isHide ? 0 : 300).alpha(isHide ? 1 : 0).setInterpolator(new OvershootInterpolator());
    }

    private String getCurrentPkgName() {
        String pkgName = getIntent().getStringExtra("pkgName");

        try {
            String trimmedPath = Helper.trimPath(fpu.getPathJava(sc_id));
            String substring = current_path.substring(current_path.indexOf(trimmedPath) + trimmedPath.length());

            if (substring.endsWith("/")) {
                substring = substring.substring(0, substring.length() - 1);
            }

            if (substring.startsWith("/")) {
                substring = substring.substring(1);
            }

            String replace = substring.replace("/", ".");
            return replace.isEmpty() ? pkgName : pkgName + "." + replace;
        } catch (Exception e) {
            return pkgName;
        }
    }

    private void showCreateDialog() {
        DialogCreateNewFileLayoutBinding dialogBinding = DialogCreateNewFileLayoutBinding.inflate(getLayoutInflater());
        var inputText = dialogBinding.inputText;

        var dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogBinding.getRoot())
                .setTitle(R.string.assets_manager_add_new)
                .setMessage(R.string.manage_java_file_extension_auto_added)
                .setNegativeButton(R.string.common_word_cancel, (dialogInterface, i) -> dialogInterface.dismiss())
                .setPositiveButton(R.string.common_word_create, null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            inputText.requestFocus();

            Button positiveButton = ((androidx.appcompat.app.AlertDialog) dialogInterface).getButton(DialogInterface.BUTTON_POSITIVE);
            positiveButton.setOnClickListener(view -> {
                String name = Helper.getText(inputText);
                if (name.isEmpty()) {
                    SketchwareUtil.toastError(Helper.getResString(R.string.manage_java_invalid_file_name));
                    return;
                }

                String packageName = getCurrentPkgName();
                String extension;
                String newFileContent;
                boolean isFolder = false;

                int checkedChipId = dialogBinding.chipGroupTypes.getCheckedChipId();
                if (checkedChipId == R.id.chip_java_class) {
                    newFileContent = String.format(CLASS_TEMPLATE, packageName, name);
                    extension = ".java";
                } else if (checkedChipId == R.id.chip_java_activity) {
                    newFileContent = String.format(ACTIVITY_TEMPLATE, packageName, name);
                    extension = ".java";
                } else if (checkedChipId == R.id.chip_kotlin_class) {
                    newFileContent = String.format(KT_CLASS_TEMPLATE, packageName, name);
                    extension = ".kt";
                } else if (checkedChipId == R.id.chip_kotlin_activity) {
                    newFileContent = String.format(KT_ACTIVITY_TEMPLATE, packageName, name);
                    extension = ".kt";
                } else if (checkedChipId == R.id.chip_folder) {
                    isFolder = true;
                    extension = "";
                    newFileContent = "";
                } else {
                    SketchwareUtil.toast(Helper.getResString(R.string.manage_assets_select_file_type));
                    return;
                }
                String targetPath = new File(current_path, name + extension).getAbsolutePath();
                if (FileUtil.isExistFile(targetPath)) {
                    SketchwareUtil.toastError(Helper.getResString(isFolder ? R.string.manage_java_folder_already_exists : R.string.manage_java_file_already_exists));
                    return;
                }

                if (isFolder) {
                    FileUtil.makeDir(targetPath);
                } else {
                    FileUtil.writeFile(targetPath, newFileContent);
                }

                if (FileUtil.isExistFile(targetPath)) {
                    refresh();
                    SketchwareUtil.toast(Helper.getResString(isFolder ? R.string.manage_java_folder_created_successfully : R.string.manage_assets_file_created_successfully));
                    dialog.dismiss();
                } else {
                    SketchwareUtil.toastError(Helper.getResString(isFolder ? R.string.manage_java_failed_to_create_folder : R.string.manage_java_failed_to_create_file));
                }
            });

            dialog.show();

            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            inputText.requestFocus();

            dialogBinding.chipFolder.setVisibility(View.VISIBLE);
            dialogBinding.chipJavaClass.setVisibility(View.VISIBLE);
            dialogBinding.chipJavaActivity.setVisibility(View.VISIBLE);
            dialogBinding.chipKotlinClass.setVisibility(View.VISIBLE);
            dialogBinding.chipKotlinActivity.setVisibility(View.VISIBLE);
        });

        dialog.show();
    }

    private void showImportDialog() {
        FilePickerOptions options = FilePickerPreferences.apply(new FilePickerOptions(), "java_import");
        options.setMultipleSelection(true);
        options.setSelectionMode(FilePickerOptions.SelectionMode.BOTH);
        options.setExtensions(new String[]{"java", "kt"});
        options.setTitle(Helper.getResString(R.string.manage_java_select_java_kotlin_files));

        FilePickerCallback callback = new FilePickerCallback() {
            @Override
            public void onFilesSelected(List<File> files) {
                ExecutorService executor = Executors.newSingleThreadExecutor();
                executor.execute(() -> {
                    for (File file : files) {
                        File target = new File(current_path, file.getName());
                        if (file.isDirectory()) {
                            try {
                                String sourcePath = file.getCanonicalPath();
                                String targetPath = target.getCanonicalPath();
                                String sourcePrefix = sourcePath.endsWith(File.separator)
                                        ? sourcePath
                                        : sourcePath + File.separator;
                                if (targetPath.equals(sourcePath) || targetPath.startsWith(sourcePrefix)) {
                                    runOnUiThread(() -> SketchwareUtil.toastError("Cannot import a folder into itself"));
                                    continue;
                                }
                                FileUtil.copyDirectory(file, target);
                            } catch (IOException e) {
                                runOnUiThread(() -> SketchwareUtil.toastError(e.getMessage()));
                            }
                            continue;
                        }
                        String fileContent = FileUtil.readFile(file.getAbsolutePath());

                        if (fileContent.contains("package ")) {
                            fileContent = fileContent.replaceFirst(PACKAGE_DECL_REGEX, "package " + getCurrentPkgName() + (file.getName().endsWith(".java") ? ";" : "") + "\n");
                        }

                        FileUtil.writeFile(target.getAbsolutePath(), fileContent);
                    }
                    runOnUiThread(ManageJavaActivity.this::refresh);
                    executor.shutdown();
                });
            }
        };

        new FilePickerDialogFragment(options, callback).show(getSupportFragmentManager(), "filePicker");
    }

    private void showRenameDialog(int position) {
        DialogInputLayoutBinding dialogBinding = DialogInputLayoutBinding.inflate(getLayoutInflater());

        var inputText = dialogBinding.inputText;
        var renameOccurrencesCheckBox = dialogBinding.renameOccurrencesCheckBox;

        var dialog = new MaterialAlertDialogBuilder(this).setTitle(Helper.getResString(R.string.manage_assets_rename_item_title, filesAdapter.getFileName(position))).setView(dialogBinding.getRoot()).setNegativeButton(R.string.common_word_cancel, (dialogInterface, i) -> dialogInterface.dismiss()).setPositiveButton(R.string.assets_manager_rename, (dialogInterface, i) -> {
            String newName = Helper.getText(inputText).trim();
            if (!newName.isEmpty()) {
                String oldPath = filesAdapter.getItem(position);
                String newPath = new File(current_path, newName).getAbsolutePath();
                boolean isFolder = filesAdapter.isFolder(position);
                String oldFullName = filesAdapter.getFullName(position);
                String oldNameWoExt = filesAdapter.getFileNameWoExt(position);
                String newNameWoExt = FileUtil.getFileNameNoExtension(newName);
                String newFullName = oldFullName.endsWith(oldNameWoExt)
                        ? oldFullName.substring(0, oldFullName.length() - oldNameWoExt.length()) + newNameWoExt
                        : newNameWoExt;
                boolean renameOccurrences = !isFolder && renameOccurrencesCheckBox.isChecked();

                if (!FileUtil.renameFile(oldPath, newPath)) {
                    File tempFile = new File(newPath + ".tmp_rename");
                    if (!FileUtil.isExistFile(oldPath) && tempFile.exists()) {
                        tempFile.renameTo(new File(oldPath));
                    }
                    if (!FileUtil.isExistFile(oldPath)) {
                        refresh();
                    }
                    SketchwareUtil.toastError(Helper.getResString(R.string.common_error_unknown));
                    dialogInterface.dismiss();
                    return;
                }

                if (!isFolder) {
                    ArrayList<String> javaManifestList = frc.getJavaManifestList();
                    if (javaManifestList.contains(oldFullName)) {
                        javaManifestList.remove(oldFullName);
                        if (renameOccurrences) {
                            javaManifestList.add(newFullName);
                        } else {
                            SketchwareUtil.toast(Helper.getResString(R.string.manage_java_note_removed_activity_from_manifest));
                        }
                        FileUtil.writeFile(fpu.getManifestJava(sc_id), new Gson().toJson(javaManifestList));
                    }

                    ArrayList<String> serviceManifestList = frc.getServiceManifestList();
                    if (renameOccurrences && !oldFullName.equals(newFullName)
                            && serviceManifestList.contains(oldFullName)) {
                        serviceManifestList.remove(oldFullName);
                        serviceManifestList.add(newFullName);
                        FileUtil.writeFile(fpu.getManifestService(sc_id), new Gson().toJson(serviceManifestList));
                    } else if (!renameOccurrences && !oldFullName.equals(newFullName)
                            && serviceManifestList.contains(oldFullName)) {
                        serviceManifestList.remove(oldFullName);
                        FileUtil.writeFile(fpu.getManifestService(sc_id), new Gson().toJson(serviceManifestList));
                        SketchwareUtil.toast(Helper.getResString(R.string.manage_java_removed_service_from_manifest, oldFullName));
                    }

                    if (renameOccurrences && !oldNameWoExt.isEmpty()) {
                        try {
                            String fileContent = Files.readString(Paths.get(newPath), StandardCharsets.UTF_8);
                            FileUtil.writeFile(newPath, replaceClassOccurrencesPreservingPackage(
                                    fileContent, oldNameWoExt, newNameWoExt, newPath.endsWith(".kt")));
                        } catch (IOException e) {
                            SketchwareUtil.toastError(Helper.getResString(R.string.common_error_unknown));
                        }
                    }
                }

                refresh();
                SketchwareUtil.toast(Helper.getResString(R.string.common_word_renamed_successfully));
            }
            dialogInterface.dismiss();
        }).create();

        inputText.setText(filesAdapter.getFileName(position));
        boolean isFolder = filesAdapter.isFolder(position);

        inputText.setText(filesAdapter.getFileName(position));

        if (!isFolder) {
            renameOccurrencesCheckBox.setVisibility(View.VISIBLE);
            renameOccurrencesCheckBox.setText(Helper.getResString(R.string.manage_java_rename_occurrences_in_file, filesAdapter.getFileNameWoExt(position)));
        }
        dialog.show();

        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        inputText.requestFocus();
    }

    static String replaceClassOccurrencesPreservingPackage(String content, String oldName, String newName, boolean isKotlin) {
        if (oldName.isEmpty()) {
            return content;
        }
        int replaceStart = findPackageStatementEnd(content);
        StringBuilder result = new StringBuilder(content.length());
        result.append(content, 0, replaceStart);
        int i = replaceStart;
        int len = content.length();
        int oldLen = oldName.length();
        while (i < len) {
            int idx = content.indexOf(oldName, i);
            if (idx < 0) {
                result.append(content, i, len);
                break;
            }
            boolean leftBoundary;
            if (idx == 0) {
                leftBoundary = true;
            } else {
                int before = content.codePointBefore(idx);
                if (isKotlin && before == '$') {
                    int beforeDollarIdx = idx - 1;
                    if (beforeDollarIdx == 0) {
                        leftBoundary = true;
                    } else {
                        int beforeDollar = content.codePointBefore(beforeDollarIdx);
                        leftBoundary = beforeDollar != '`' && !Character.isJavaIdentifierPart(beforeDollar);
                    }
                } else {
                    leftBoundary = !Character.isJavaIdentifierPart(before);
                }
            }
            int after = idx + oldLen;
            boolean rightBoundary = after >= len || !Character.isJavaIdentifierPart(content.codePointAt(after));
            if (leftBoundary && rightBoundary) {
                result.append(content, i, idx).append(newName);
                i = after;
            } else {
                result.append(content, i, idx + 1);
                i = idx + 1;
            }
        }
        return result.toString();
    }

    private static int findPackageStatementEnd(String content) {
        Matcher matcher = Pattern.compile("^[ \\t\\f]*package\\s+", Pattern.MULTILINE).matcher(content);
        if (!matcher.find()) {
            return 0;
        }
        int pos = matcher.end();
        int len = content.length();
        while (pos < len) {
            int cp = content.codePointAt(pos);
            if (cp == '.' || Character.isJavaIdentifierPart(cp)) {
                pos += Character.charCount(cp);
            } else {
                break;
            }
        }
        while (pos < len && (content.charAt(pos) == ' ' || content.charAt(pos) == '\t')) {
            pos++;
        }
        if (pos < len && content.charAt(pos) == ';') {
            return pos + 1;
        }
        if (pos < len && content.charAt(pos) == '\r') {
            pos++;
        }
        if (pos < len && content.charAt(pos) == '\n') {
            pos++;
        }
        return pos;
    }

    private void showDeleteDialog(int position) {
        String path = filesAdapter.getItem(position);
        boolean isFolder = filesAdapter.isFolder(position);
        // Every value that depends on the file's content must be captured BEFORE the
        // file is deleted: FileUtil.readFile (used by getFullName) creates an empty
        // file when called with a path that does not exist, so evaluating getFullName
        // after the deletion resurrects the just-deleted file as an empty file, and
        // the deleted file shows up again after refresh() as if it was never deleted.
        String fullName = isFolder ? null : filesAdapter.getFullName(position);
        boolean isInManifest = fullName != null && frc.getJavaManifestList().contains(fullName);
        boolean isServiceInManifest = fullName != null && frc.getServiceManifestList().contains(fullName);

        new MaterialAlertDialogBuilder(this).setTitle(Helper.getResString(R.string.common_delete_item_title, filesAdapter.getFileName(position))).setMessage((Helper.getResString(isFolder ? R.string.common_delete_folder_question : R.string.common_delete_file_question) + " " + (isInManifest ? Helper.getResString(R.string.manage_java_delete_removes_from_manifest) + " " : "") + Helper.getResString(R.string.common_action_cannot_be_undone))).setPositiveButton(R.string.common_word_delete, (dialog, which) -> {
            FileUtil.deleteFile(path);

            if (!isFolder && !FileUtil.isExistFile(path)) {
                if (isInManifest) {
                    frc.getJavaManifestList().remove(fullName);
                    FileUtil.writeFile(fpu.getManifestJava(sc_id), new Gson().toJson(frc.listJavaManifest));
                }

                if (isServiceInManifest) {
                    frc.getServiceManifestList().remove(fullName);
                    FileUtil.writeFile(fpu.getManifestService(sc_id), new Gson().toJson(frc.listServiceManifest));
                }
            }

            refresh();

            if (FileUtil.isExistFile(path)) {
                SketchwareUtil.toastError(Helper.getResString(R.string.common_error_unknown));
            } else {
                SketchwareUtil.toast(Helper.getResString(R.string.common_word_deleted_successfully));
            }
        }).setNegativeButton(R.string.common_word_cancel, null).create().show();
    }

    private void refresh() {
        if (!FileUtil.isExistFile(fpu.getPathJava(sc_id))) {
            FileUtil.makeDir(fpu.getPathJava(sc_id));
        }

        if (!FileUtil.isExistFile(fpu.getManifestJava(sc_id))) {
            FileUtil.writeFile(fpu.getManifestJava(sc_id), "");
        }

        currentTree.clear();
        FileUtil.listDir(current_path, currentTree);
        Helper.sortPaths(currentTree);

        filesAdapter = new FilesAdapter(currentTree);

        binding.filesListRecyclerView.setAdapter(filesAdapter);

        binding.noContentLayout.setVisibility(currentTree.isEmpty() ? View.VISIBLE : View.GONE);
    }

    public class FilesAdapter extends RecyclerView.Adapter<FilesAdapter.ViewHolder> {
        private final List<String> currentTree;

        public FilesAdapter(List<String> currentTree) {
            this.currentTree = currentTree;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ManageJavaItemHsBinding binding = ManageJavaItemHsBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(binding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            var binding = holder.binding;
            String fileName = getFileName(position);

            holder.binding.title.setText(fileName);

            binding.getRoot().setOnClickListener(view -> {
                if (isFolder(position)) {
                    current_path = filesAdapter.getItem(position);
                    refresh();
                    return;
                }
                goEditFile(position);
            });
            binding.getRoot().setOnLongClickListener(view -> {
                itemContextMenu(view, position, Gravity.CENTER);
                return true;
            });

            if (isFolder(position)) {
                holder.binding.icon.setImageResource(R.drawable.ic_mtrl_folder);
            } else if (fileName.endsWith(".java")) {
                holder.binding.icon.setImageResource(R.drawable.ic_mtrl_java);
            } else if (fileName.endsWith(".kt")) {
                holder.binding.icon.setImageResource(R.drawable.ic_mtrl_kotlin);
            }

            Helper.applyRipple(ManageJavaActivity.this, holder.binding.more);

            holder.binding.more.setOnClickListener(v -> itemContextMenu(v, position, Gravity.RIGHT));
        }

        @Override
        public int getItemCount() {
            return currentTree.size();
        }

        public String getItem(int position) {
            return currentTree.get(position);
        }

        /**
         * Gets the full package name of the Java/Kotlin file.
         *
         * @param position The Java/Kotlin file's position in this adapter's {@code ArrayList}
         * @return The full package name of the Java/Kotlin file
         */
        public String getFullName(int position) {
            String readFile = FileUtil.readFile(getItem(position));

            if (!readFile.contains("package ")) {
                return getFileNameWoExt(position);
            }

            Matcher m = Pattern.compile(PACKAGE_DECL_REGEX).matcher(readFile);
            if (m.find()) {
                return m.group(1) + "." + getFileNameWoExt(position);
            }

            return getFileNameWoExt(position);
        }

        /**
         * @param position The Java file's position in this adapter's {@code ArrayList}
         * @return The file's filename with extension
         * @see ManageJavaActivity.FilesAdapter#getFileNameWoExt(int)
         */
        public String getFileName(int position) {
            String item = getItem(position);
            return item.substring(item.lastIndexOf("/") + 1);
        }

        /**
         * @param position The Java file's position in this adapter's {@code ArrayList}
         * @return The file's filename without extension
         * @see ManageJavaActivity.FilesAdapter#getFileName(int)
         */
        public String getFileNameWoExt(int position) {
            return FileUtil.getFileNameNoExtension(getItem(position));
        }

        public boolean isFolder(int position) {
            return FileUtil.isDirectory(getItem(position));
        }

        public void goEditFile(int position) {
            Intent intent = new Intent();
            intent.setClass(getApplicationContext(), SrcCodeEditor.class);
            intent.putExtra("java", "");
            intent.putExtra("title", getFileName(position));
            intent.putExtra("content", getItem(position));

            startActivity(intent);
        }

        private void itemContextMenu(View v, int position, int gravity) {
            PopupMenu popupMenu = new PopupMenu(ManageJavaActivity.this, v, gravity);
            popupMenu.inflate(R.menu.popup_menu_double);

            Menu popupMenuMenu = popupMenu.getMenu();
            popupMenuMenu.clear();

            boolean isActivityInManifest = frc.getJavaManifestList().contains(getFullName(position));
            boolean isServiceInManifest = frc.getServiceManifestList().contains(getFullName(position));

            if (!isFolder(position)) {
                if (isActivityInManifest) {
                    popupMenuMenu.add(Menu.NONE, 0, Menu.NONE, R.string.manage_java_remove_activity_from_manifest);
                } else if (!isServiceInManifest) {
                    popupMenuMenu.add(Menu.NONE, 1, Menu.NONE, R.string.manage_java_add_as_activity_to_manifest);
                }

                if (isServiceInManifest) {
                    popupMenuMenu.add(Menu.NONE, 2, Menu.NONE, R.string.manage_java_remove_service_from_manifest);
                } else if (!isActivityInManifest) {
                    popupMenuMenu.add(Menu.NONE, 3, Menu.NONE, R.string.manage_java_add_as_service_to_manifest);
                }

                popupMenuMenu.add(Menu.NONE, 4, Menu.NONE, R.string.common_word_edit);
                popupMenuMenu.add(Menu.NONE, 5, Menu.NONE, R.string.msg_edit_with);
            }

            popupMenuMenu.add(Menu.NONE, 6, Menu.NONE, R.string.assets_manager_rename);
            popupMenuMenu.add(Menu.NONE, 7, Menu.NONE, R.string.common_word_delete);

            popupMenu.setOnMenuItemClickListener(item -> {
                switch (item.getItemId()) {
                    case 1 -> {
                        frc.getJavaManifestList().add(getFullName(position));
                        FileUtil.writeFile(fpu.getManifestJava(sc_id), new Gson().toJson(frc.listJavaManifest));
                        SketchwareUtil.toast(Helper.getResString(R.string.manage_java_added_as_activity_to_manifest, getFileNameWoExt(position)));
                    }
                    case 0 -> {
                        if (frc.getJavaManifestList().remove(getFullName(position))) {
                            FileUtil.writeFile(fpu.getManifestJava(sc_id), new Gson().toJson(frc.listJavaManifest));
                            SketchwareUtil.toast(Helper.getResString(R.string.manage_java_removed_activity_from_manifest, getFileNameWoExt(position)));
                        } else {
                            SketchwareUtil.toast(Helper.getResString(R.string.manage_java_activity_not_in_manifest));
                        }
                    }
                    case 3 -> {
                        frc.getServiceManifestList().add(getFullName(position));
                        FileUtil.writeFile(fpu.getManifestService(sc_id), new Gson().toJson(frc.listServiceManifest));
                        SketchwareUtil.toast(Helper.getResString(R.string.manage_java_added_as_service_to_manifest, getFileNameWoExt(position)));
                    }
                    case 2 -> {
                        if (frc.getServiceManifestList().remove(getFullName(position))) {
                            FileUtil.writeFile(fpu.getManifestService(sc_id), new Gson().toJson(frc.listServiceManifest));
                            SketchwareUtil.toast(Helper.getResString(R.string.manage_java_removed_service_from_manifest, getFileNameWoExt(position)));
                        } else {
                            SketchwareUtil.toast(Helper.getResString(R.string.manage_java_service_not_in_manifest));
                        }
                    }
                    case 4 -> goEditFile(position);
                    case 5 -> {
                        Intent launchIntent = new Intent(Intent.ACTION_VIEW);
                        launchIntent.setDataAndType(Uri.fromFile(new File(getItem(position))), "text/plain");
                        startActivity(launchIntent);
                    }
                    case 6 -> showRenameDialog(position);
                    case 7 -> showDeleteDialog(position);
                    default -> {
                        return false;
                    }
                }

                return true;
            });

            popupMenu.show();
        }

        public class ViewHolder extends RecyclerView.ViewHolder {
            ManageJavaItemHsBinding binding;

            public ViewHolder(ManageJavaItemHsBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
