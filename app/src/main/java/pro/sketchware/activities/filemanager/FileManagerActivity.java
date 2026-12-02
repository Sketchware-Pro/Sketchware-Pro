package pro.sketchware.activities.filemanager;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.MimeTypeMap;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import mod.hey.studios.code.SrcCodeEditor;
import pro.sketchware.R;
import pro.sketchware.databinding.ActivityFileManagerBinding;
import pro.sketchware.databinding.ManageJavaItemHsBinding;
import pro.sketchware.utility.FilePathUtil;

/** Browses the project's assets, which are included when the project is built. */
public class FileManagerActivity extends BaseAppCompatActivity {
    private static final String CURRENT_DIRECTORY = "current_directory";
    private static final List<String> TEXT_EXTENSIONS = Arrays.asList("txt", "xml", "java", "json", "csv", "html", "css", "js", "md", "log", "sql", "yml", "yaml", "properties", "ini", "kt", "toml", "kts", "php", "py", "ts", "sh", "c", "h", "hpp", "cpp");
    private ActivityFileManagerBinding binding;
    private File root;
    private File current;
    private final List<File> entries = new ArrayList<>();
    private final FileAdapter adapter = new FileAdapter();
    private boolean importing;

    private final ActivityResultLauncher<Intent> filePicker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    importDocument(result.getData().getData(), false);
                }
            });
    private final ActivityResultLauncher<Intent> folderPicker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    importDocument(result.getData().getData(), true);
                }
            });

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        String projectId = getIntent().getStringExtra("sc_id");
        if (projectId == null || projectId.isEmpty()) {
            finish();
            return;
        }
        binding = ActivityFileManagerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        try {
            root = new File(new FilePathUtil().getPathAssets(projectId)).getCanonicalFile();
            if (!root.isDirectory() && !root.mkdirs()) throw new IOException(root.toString());
            current = root;
            if (state != null) {
                String savedPath = state.getString(CURRENT_DIRECTORY);
                if (savedPath != null) {
                    File saved = new File(savedPath).getCanonicalFile();
                    if (isInsideRoot(saved) && saved.isDirectory()) current = saved;
                }
            }
        } catch (IOException e) {
            error(e);
            finish();
            return;
        }
        binding.toolbar.setNavigationOnClickListener(v -> goBack());
        binding.list.setLayoutManager(new LinearLayoutManager(this));
        binding.list.setAdapter(adapter);
        binding.add.setOnClickListener(v -> showAddSheet());
        binding.search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            public void onTextChanged(CharSequence s, int start, int before, int count) { refresh(); }
            public void afterTextChanged(Editable s) { }
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { goBack(); }
        });
        refresh();
    }

    @Override public void onResume() {
        super.onResume();
        if (current != null && binding != null) refresh();
    }

    @Override protected void onSaveInstanceState(@NonNull Bundle out) {
        if (current != null) out.putString(CURRENT_DIRECTORY, current.getAbsolutePath());
        super.onSaveInstanceState(out);
    }

    private boolean isInsideRoot(File file) {
        return file.equals(root) || file.getPath().startsWith(root.getPath() + File.separator);
    }

    private void goBack() {
        if (importing) return;
        if (current.equals(root)) finish();
        else {
            current = current.getParentFile();
            binding.search.setText("");
            refresh();
        }
    }

    private void refresh() {
        if (current == null || binding == null) return;
        String relative = current.equals(root) ? "" : current.getPath().substring(root.getPath().length());
        binding.path.setText(getString(R.string.file_manager_root) + relative);
        entries.clear();
        File[] files = current.listFiles();
        String query = binding.search.getText().toString().trim().toLowerCase(Locale.ROOT);
        if (files != null) {
            for (File file : files) {
                // Do not follow links out of the project (including when deleting folders).
                if (!Files.isSymbolicLink(file.toPath()) && file.getName().toLowerCase(Locale.ROOT).contains(query)) entries.add(file);
            }
        }
        entries.sort(Comparator.comparing((File f) -> !f.isDirectory()).thenComparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        adapter.notifyDataSetChanged();
        binding.empty.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showAddSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        LinearLayout content = sheetContent();
        addSheetAction(content, R.string.file_manager_import_file, () -> launchPicker(false, sheet));
        addSheetAction(content, R.string.file_manager_create_file, () -> { sheet.dismiss(); nameDialog(null, false); });
        addSheetAction(content, R.string.file_manager_import_folder, () -> launchPicker(true, sheet));
        addSheetAction(content, R.string.file_manager_create_folder, () -> { sheet.dismiss(); nameDialog(null, true); });
        sheet.setContentView(content);
        sheet.show();
    }

    private void launchPicker(boolean folder, BottomSheetDialog sheet) {
        sheet.dismiss();
        Intent intent = new Intent(folder ? Intent.ACTION_OPEN_DOCUMENT_TREE : Intent.ACTION_OPEN_DOCUMENT);
        if (!folder) {
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
        }
        try { (folder ? folderPicker : filePicker).launch(intent); }
        catch (ActivityNotFoundException e) { error(e); }
    }

    private LinearLayout sheetContent() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, padding);
        return layout;
    }

    private void addSheetAction(LinearLayout layout, int text, Runnable action) {
        TextView row = new TextView(this);
        row.setText(text);
        row.setTextAppearance(androidx.appcompat.R.style.TextAppearance_AppCompat_Subhead);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        row.setPadding(padding, padding, padding, padding);
        row.setOnClickListener(v -> action.run());
        layout.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void itemSheet(File file) {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        LinearLayout content = sheetContent();
        TextView title = new TextView(this);
        title.setText(file.getName());
        title.setPadding(16, 16, 16, 16);
        content.addView(title);
        addSheetAction(content, R.string.file_manager_rename, () -> { sheet.dismiss(); nameDialog(file, file.isDirectory()); });
        addSheetAction(content, R.string.file_manager_delete, () -> { sheet.dismiss(); deleteDialog(file); });
        sheet.setContentView(content);
        sheet.show();
    }

    private static boolean validName(String name) {
        return !name.isEmpty() && !name.equals(".") && !name.equals("..") && !name.contains("/") && !name.contains("\\") && name.indexOf('\0') < 0;
    }

    private void nameDialog(File original, boolean folder) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint(R.string.file_manager_name);
        if (original != null) { input.setText(original.getName()); input.selectAll(); }
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(original != null ? R.string.file_manager_rename : folder ? R.string.file_manager_create_folder : R.string.file_manager_create_file)
                .setView(input).setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(original != null ? R.string.file_manager_rename : R.string.common_word_create, null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (!validName(name)) { input.setError(getString(R.string.file_manager_invalid_name)); return; }
            File target = new File(current, name);
            if (original != null && target.equals(original)) { dialog.dismiss(); return; }
            if (target.exists()) { input.setError(getString(R.string.file_manager_exists)); return; }
            try {
                boolean success = original != null ? original.renameTo(target) : folder ? target.mkdir() : target.createNewFile();
                if (!success) throw new IOException(name);
                dialog.dismiss();
                refresh();
            } catch (IOException | SecurityException e) { error(e); }
        }));
        dialog.show();
    }

    private void deleteDialog(File file) {
        new MaterialAlertDialogBuilder(this).setTitle(R.string.file_manager_delete)
                .setMessage(getString(R.string.file_manager_delete_confirm, file.getName()))
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.file_manager_delete, (d, which) -> {
                    try { deleteRecursively(file); } catch (IOException | SecurityException e) { error(e); }
                    refresh();
                }).show();
    }

    private static void deleteRecursively(File file) throws IOException {
        if (file.isDirectory() && !Files.isSymbolicLink(file.toPath())) {
            File[] children = file.listFiles();
            if (children == null) throw new IOException(file.getName());
            for (File child : children) deleteRecursively(child);
        }
        if (!file.delete()) throw new IOException(file.getName());
    }

    private void importDocument(Uri selected, boolean folder) {
        File destination = current;
        importing = true;
        binding.add.setEnabled(false);
        binding.list.setEnabled(false);
        Toast.makeText(this, R.string.file_manager_loading, Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            Exception failure = null;
            File staging = null;
            try {
                // Stage outside assets so partially imported content is never built or browsed.
                staging = Files.createTempDirectory(root.getParentFile().toPath(), ".file-manager-import-").toFile();
                Uri document = folder ? DocumentsContract.buildDocumentUriUsingTree(selected, DocumentsContract.getTreeDocumentId(selected)) : selected;
                File imported = copyDocument(document, selected, staging, folder);
                File target = new File(destination, imported.getName());
                if (target.exists()) throw new IOException(getString(R.string.file_manager_exists) + " " + target.getName());
                Files.move(imported.toPath(), target.toPath());
            } catch (Exception e) { failure = e; }
            finally {
                if (staging != null) {
                    try { deleteRecursively(staging); } catch (Exception ignored) { }
                }
            }
            Exception result = failure;
            runOnUiThread(() -> {
                importing = false;
                if (!isFinishing() && !isDestroyed()) {
                    binding.add.setEnabled(true);
                    binding.list.setEnabled(true);
                    if (result != null) error(result);
                    refresh();
                }
            });
        }).start();
    }

    private File copyDocument(Uri document, Uri tree, File parent, boolean directory) throws IOException {
        String name;
        try (Cursor cursor = getContentResolver().query(document, new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            if (cursor == null || !cursor.moveToFirst()) throw new IOException("Cannot read document name");
            name = cursor.getString(0);
        }
        if (name == null || !validName(name)) throw new IOException(getString(R.string.file_manager_invalid_name));
        File target = new File(parent, name);
        // Never merge or overwrite existing content. Clean up only what this import created.
        if (target.exists()) throw new IOException(getString(R.string.file_manager_exists) + " " + name);
        if (directory ? !target.mkdir() : !target.createNewFile()) throw new IOException(name);
        try {
            if (directory) {
                Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(document));
                try (Cursor cursor = getContentResolver().query(children, new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null)) {
                    if (cursor == null) throw new IOException("Cannot read folder");
                    while (cursor.moveToNext()) {
                        Uri child = DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0));
                        copyDocument(child, tree, target, DocumentsContract.Document.MIME_TYPE_DIR.equals(cursor.getString(1)));
                    }
                }
            } else {
                try (InputStream in = getContentResolver().openInputStream(document); FileOutputStream out = new FileOutputStream(target)) {
                    if (in == null) throw new IOException("Cannot open document");
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                }
            }
        } catch (Exception e) {
            try { deleteRecursively(target); } catch (Exception ignored) { }
            if (e instanceof IOException) throw (IOException) e;
            throw new IOException(e);
        }
        return target;
    }

    private void openFile(File file) {
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (TEXT_EXTENSIONS.contains(extension)) {
            Intent intent = new Intent(this, SrcCodeEditor.class);
            intent.putExtra("title", name);
            intent.putExtra("content", file.getAbsolutePath());
            startActivity(intent);
        } else {
            try {
                Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", file);
                String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
                Intent intent = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime == null ? "*/*" : mime)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(intent);
            } catch (ActivityNotFoundException | IllegalArgumentException e) {
                Toast.makeText(this, R.string.file_manager_no_viewer, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void error(Exception e) {
        Toast.makeText(this, getString(R.string.file_manager_error, e.getLocalizedMessage()), Toast.LENGTH_LONG).show();
    }

    private class FileAdapter extends RecyclerView.Adapter<FileAdapter.Holder> {
        @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(ManageJavaItemHsBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }
        @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
            File file = entries.get(position);
            holder.row.title.setText(file.getName());
            holder.row.icon.setImageResource(file.isDirectory() ? R.drawable.ic_mtrl_folder : R.drawable.ic_mtrl_file);
            holder.row.getRoot().setOnClickListener(v -> {
                if (importing) return;
                if (file.isDirectory()) {
                    current = file;
                    binding.search.setText("");
                    refresh();
                } else openFile(file);
            });
            holder.row.getRoot().setOnLongClickListener(v -> { if (!importing) itemSheet(file); return true; });
            holder.row.more.setContentDescription(getString(R.string.file_manager_item_options, file.getName()));
            holder.row.more.setOnClickListener(v -> { if (!importing) itemSheet(file); });
        }
        @Override public int getItemCount() { return entries.size(); }
        class Holder extends RecyclerView.ViewHolder {
            final ManageJavaItemHsBinding row;
            Holder(ManageJavaItemHsBinding row) { super(row.getRoot()); this.row = row; }
        }
    }
}
