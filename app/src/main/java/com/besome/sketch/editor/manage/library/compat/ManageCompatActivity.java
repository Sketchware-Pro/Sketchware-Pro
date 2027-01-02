package com.besome.sketch.editor.manage.library.compat;

import pro.sketchware.utility.UI;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;

import com.besome.sketch.beans.ProjectLibraryBean;
import com.besome.sketch.editor.manage.library.material3.Material3LibraryManager;
import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.databinding.ManageLibraryManageCompatBinding;

public class ManageCompatActivity extends BaseAppCompatActivity implements View.OnClickListener {

    private ProjectLibraryBean compatLibraryBean;
    private ProjectLibraryBean firebaseLibraryBean;
    private ManageLibraryManageCompatBinding binding;

    private void showWarningDialog(String value) {
        new MaterialAlertDialogBuilder(this)
                .setIcon(R.drawable.ic_mtrl_warning)
                .setTitle(R.string.common_word_warning)
                .setMessage(value)
                .setPositiveButton(R.string.common_word_ok, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void configureLibraryDialog() {
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this);
        dialog.setTitle(R.string.common_word_warning);
        dialog.setIcon(R.drawable.delete_96);
        dialog.setMessage(R.string.design_library_message_confirm_uncheck_appcompat_and_design);
        dialog.setCancelable(false);
        dialog.setPositiveButton(R.string.common_word_delete, (v, which) -> {
            binding.libSwitch.setChecked(false);
            v.dismiss();
        });
        dialog.setNegativeButton(R.string.common_word_cancel, (v, which) -> {
            binding.libSwitch.setChecked(true);
            v.dismiss();
        });
        dialog.show();
    }

    private void configure() {
        binding.libSwitch.setChecked("Y".equals(compatLibraryBean.useYn));
    }

    @Override
    public void onClick(View v) {
        if (v.getId() == R.id.layout_switch) {
            binding.libSwitch.setChecked(!binding.libSwitch.isChecked());
            if (!binding.libSwitch.isChecked() && "Y".equals(firebaseLibraryBean.useYn)) {
                showWarningDialog(Helper.getResString(R.string.design_library_appcompat_need_firebase_disable));
                binding.libSwitch.setChecked(true);
                return;
            }

            if (!binding.libSwitch.isChecked() && new Material3LibraryManager(compatLibraryBean).isMaterial3Enabled()) {
                showWarningDialog(Helper.getResString(R.string.design_library_appcompat_need_m3_disable));
                binding.libSwitch.setChecked(true);
                return;
            }

            if ("Y".equals(compatLibraryBean.useYn) && !binding.libSwitch.isChecked()) {
                configureLibraryDialog();
            }
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ManageLibraryManageCompatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UI.addSystemWindowInsetToPadding(binding.getRoot(), true, true, true, true);

        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowTitleEnabled(true);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                compatLibraryBean.useYn = binding.libSwitch.isChecked() ? "Y" : "N";
                Intent intent = new Intent();
                intent.putExtra("compat", compatLibraryBean);
                setResult(RESULT_OK, intent);
                finish();
            }
        });

        compatLibraryBean = getIntent().getParcelableExtra("compat");
        firebaseLibraryBean = getIntent().getParcelableExtra("firebase");
        binding.layoutSwitch.setOnClickListener(this);
        binding.tvDesc.setText(Helper.getResString(R.string.design_library_appcompat_description));
        binding.tvEnable.setText(Helper.getResString(R.string.design_library_settings_title_enabled));
        binding.tvWarning.setText(Helper.getResString(R.string.design_library_message_slow_down_compilation_time));
        configure();
    }
}
