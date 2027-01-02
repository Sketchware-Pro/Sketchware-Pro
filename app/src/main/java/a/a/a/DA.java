package a.a.a;

import android.Manifest;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import pro.sketchware.R;
import pro.sketchware.utility.FileUtil;

public abstract class DA extends qA {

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
                    b(pendingRequestCode);
                } else {
                    e(pendingRequestCode);
                }
            });

    public DA() {
    }

    public boolean a(int var1) {
        boolean var2 = c();
        if (!var2) {
            d(var1);
        }

        return var2;
    }

    public abstract void b(int var1);

    public abstract void c(int var1);

    public boolean c() {
        return FileUtil.hasStoragePermission(requireContext());
    }

    public abstract void d();

    public void d(int var1) {
        if (!Sp.a) {
            boolean allFilesAccess = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R;
            MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(super.a);
            dialog.setTitle(allFilesAccess ? R.string.title_android_11_storage_access : R.string.common_message_permission_title_storage);
            dialog.setIcon(R.drawable.break_warning_96_red);
            dialog.setMessage(allFilesAccess ? R.string.main_android11_storage_permission_message : R.string.common_message_permission_storage);
            dialog.setPositiveButton(allFilesAccess ? R.string.common_word_settings : R.string.common_word_ok, (view, which) -> {
                if (!UiUtils.a()) {
                    requestStoragePermission(var1);
                    view.dismiss();
                }
            });
            dialog.setNegativeButton(R.string.common_word_cancel, (view, which) -> {
                d();
                view.dismiss();
            });
            dialog.setOnDismissListener(dialog1 -> Sp.a = false);
            dialog.setCancelable(false);
            dialog.create().setCanceledOnTouchOutside(false);
            dialog.show();
            Sp.a = true;
        }
    }

    public void requestStoragePermission(int requestCode) {
        pendingRequestCode = requestCode;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            waitingForAllFilesAccess = true;
            FileUtil.requestAllFilesAccessPermission(requireContext());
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
            if (c()) {
                b(pendingRequestCode);
            } else {
                e(pendingRequestCode);
            }
        }
    }

    public abstract void e();

    public void e(int var1) {
        if (!Sp.a) {
            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(super.a);
            builder.setTitle(R.string.common_message_permission_title_storage);
            builder.setIcon(R.drawable.break_warning_96_red);
            builder.setMessage(R.string.common_message_permission_storage1);
            builder.setPositiveButton(R.string.common_word_settings, (view, which) -> {
                if (!UiUtils.a()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        requestStoragePermission(var1);
                    } else {
                        c(var1);
                    }
                    view.dismiss();
                }
            });
            builder.setNegativeButton(R.string.common_word_cancel, (view, which) -> {
                e();
                view.dismiss();
            });
            builder.setOnDismissListener(dialog1 -> Sp.a = false);
            builder.setCancelable(false);

            var dialog = builder.create();
            dialog.setCanceledOnTouchOutside(false);
            dialog.show();
            Sp.a = true;
        }
    }
}
