package com.besome.sketch.tools;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.text.format.Formatter;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.util.Locale;

import a.a.a.DeviceUtils;
import pro.sketchware.R;
import pro.sketchware.utility.SketchwareUtil;
import mod.hey.studios.util.Helper;

public class CollectErrorActivity extends BaseAppCompatActivity {
    @SuppressLint("SetTextI18n")
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent intent = getIntent();
        if (intent != null) {
            String error = intent.getStringExtra("error");

            var dialog = new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.common_error_an_error_occurred)
                    .setMessage(R.string.collect_error_message)
                    .setPositiveButton(R.string.common_word_copy, null)
                    .setNegativeButton(R.string.common_word_cancel, (dialogInterface, which) -> finish())
                    .setNeutralButton(R.string.collect_error_show_error, null) // null to set proper onClick listeners later without dismissing the AlertDialog
                    .setCancelable(false)
                    .show();

            TextView messageView = dialog.findViewById(android.R.id.message);

            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                messageView.setTextIsSelectable(true);
                messageView.setText(error);
            });
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                PackageInfo info;

                try {
                    info = getPackageManager().getPackageInfo(getPackageName(), 0);
                } catch (PackageManager.NameNotFoundException e) {
                    messageView.setTextIsSelectable(true);
                    messageView.setText(Helper.getResString(R.string.collect_error_package_info_failed, Log.getStackTraceString(e)));
                    return;
                }

                long fileSizeInBytes = new File(info.applicationInfo.sourceDir).length();

                Configuration config = new Configuration();
                config.setLocale(Locale.ROOT);
                Context rootContext = createConfigurationContext(config);

                String deviceInfo = "Sketchware Pro " + info.versionName + " (" + info.versionCode + ")\n"
                        + "base.apk size: " + Formatter.formatFileSize(rootContext, fileSizeInBytes) + " (" + fileSizeInBytes + " B)\n"
                        + "Locale: " + DeviceUtils.g(getApplicationContext()) + "\n"
                        + "SDK version: " + Build.VERSION.SDK_INT + "\n"
                        + "Brand: " + Build.BRAND + "\n"
                        + "Manufacturer: " + Build.MANUFACTURER + "\n"
                        + "Model: " + Build.MODEL;

                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("error", deviceInfo + "\n\n```\n" + error + "\n```");
                clipboard.setPrimaryClip(clip);
                runOnUiThread(() -> SketchwareUtil.toast(Helper.getResString(R.string.collect_error_copied), Toast.LENGTH_LONG));
            });
        }
    }
}
