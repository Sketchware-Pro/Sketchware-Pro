package com.besome.sketch.lib.base;

import android.Manifest;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import a.a.a.Sp;
import a.a.a.UiUtils;
import pro.sketchware.R;
import pro.sketchware.utility.FileUtil;

public abstract class BasePermissionAppCompatActivity extends BaseAppCompatActivity {

    private int pendingRequestCode;
    private boolean waitingForAllFilesAccess;

    private final ActivityResultLauncher<String[]> storagePermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), permissions -> {
                boolean allGranted = !permissions.isEmpty();
                for (Boolean granted : permissions.values()) {
                    if (granted == null || !granted) {
                        allGranted = false;
                        break;
                    }
                }
                if (allGranted) {
                    g(pendingRequestCode);
                } else {
                    j(pendingRequestCode);
                }
            });

    public void requestStoragePermission(int requestCode) {
        pendingRequestCode = requestCode;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            waitingForAllFilesAccess = true;
            FileUtil.requestAllFilesAccessPermission(this);
        } else {
            storagePermissionLauncher.launch(new String[]{
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.READ_EXTERNAL_STORAGE
            });
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (waitingForAllFilesAccess) {
            waitingForAllFilesAccess = false;
            if (isStoragePermissionGranted()) {
                g(pendingRequestCode);
            } else {
                j(pendingRequestCode);
            }
        }
    }

    public boolean f(int i) {
        boolean j = isStoragePermissionGranted();
        if (!j) {
            i(i);
        }
        return j;
    }

    public abstract void g(int i);

    public abstract void h(int i);

    public void i(int i) {
        if (!Sp.a) {
            boolean allFilesAccess = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R;
            MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this);
            dialog.setTitle(allFilesAccess ? R.string.title_android_11_storage_access : R.string.common_message_permission_title_storage);
            dialog.setIcon(R.drawable.break_warning_96_red);
            dialog.setMessage(allFilesAccess ? R.string.main_android11_storage_permission_message : R.string.common_message_permission_storage);
            dialog.setPositiveButton(allFilesAccess ? R.string.common_word_settings : R.string.common_word_ok, (v, which) -> {
                if (!UiUtils.a()) {
                    requestStoragePermission(i);
                    v.dismiss();
                }
            });
            dialog.setNegativeButton(R.string.common_word_cancel, (v, which) -> {
                l();
                v.dismiss();
            });
            dialog.setOnDismissListener(dialog1 -> Sp.a = false);
            dialog.setCancelable(false);
            // dialog.setCanceledOnTouchOutside(false);
            dialog.show();
            Sp.a = true;
        }
    }

    @Override
    public boolean isStoragePermissionGranted() {
        return FileUtil.hasStoragePermission(this);
    }

    public abstract void l();

    public abstract void m();

    public void j(int i) {
        if (!Sp.a) {
            MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this);
            dialog.setTitle(R.string.common_message_permission_title_storage);
            dialog.setIcon(R.drawable.break_warning_96_red);
            dialog.setMessage(R.string.common_message_permission_storage1);
            dialog.setPositiveButton(R.string.common_word_settings, (v, which) -> {
                if (!UiUtils.a()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        requestStoragePermission(i);
                    } else {
                        h(i);
                    }
                    v.dismiss();
                }
            });
            dialog.setNegativeButton(R.string.common_word_cancel, (v, which) -> {
                m();
                v.dismiss();
            });
            dialog.setOnDismissListener(dialog1 -> Sp.a = false);
            dialog.setCancelable(false);
            // dialog.setCanceledOnTouchOutside(false);
            dialog.show();
            Sp.a = true;
        }
    }
}
