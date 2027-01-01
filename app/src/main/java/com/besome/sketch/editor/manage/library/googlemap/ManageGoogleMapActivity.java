package com.besome.sketch.editor.manage.library.googlemap;

import pro.sketchware.utility.UI;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.widget.Toolbar;

import com.besome.sketch.beans.ProjectLibraryBean;
import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import a.a.a.DeviceUtils;
import a.a.a.bB;
import a.a.a.iC;
import a.a.a.UiUtils;
import mod.hey.studios.util.Helper;
import mod.jbk.editor.manage.library.LibrarySettingsImporter;
import pro.sketchware.R;
import pro.sketchware.databinding.ManageLibraryManageGooglemapBinding;

public class ManageGoogleMapActivity extends BaseAppCompatActivity implements View.OnClickListener {

    public ManageLibraryManageGooglemapBinding binding;
    private String sc_id;
    private MaterialSwitch libSwitch;
    private EditText editApiKey;
    private ProjectLibraryBean googleMapLibraryBean;

    private void openDoc() {
        if (DeviceUtils.h(getApplicationContext())) {
            try {
                Uri documentationUrl = Uri.parse("https://developers.google.com/maps/documentation/android-sdk/signup");
                Intent openDocIntent = new Intent(Intent.ACTION_VIEW);
                openDocIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                openDocIntent.setData(documentationUrl);
                openDocIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                openDocIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                openDocIntent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                startActivity(openDocIntent);
            } catch (Exception e) {
                e.printStackTrace();
                downloadChromeDialog();
            }
        } else {
            bB.a(getApplicationContext(), Helper.getResString(R.string.common_message_check_network), 0).show();
        }
    }

    private void downloadChromeDialog() {
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this);
        dialog.setIcon(R.drawable.chrome_96);
        dialog.setTitle(R.string.title_compatible_chrome_browser);
        dialog.setMessage(R.string.message_compatible_chrome_brower);
        dialog.setPositiveButton(R.string.common_word_ok, (v, which) -> {
            if (!UiUtils.a()) {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse("market://details?id=com.android.chrome"));
                startActivity(intent);
                v.dismiss();
            }
        });
        dialog.setNegativeButton(R.string.common_word_cancel, null);
        dialog.show();
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();

        if (id == R.id.btn_import) {
            LibrarySettingsImporter importer = new LibrarySettingsImporter(sc_id, iC::e);
            importer.addOnProjectSelectedListener(settings -> {
                googleMapLibraryBean = settings;
                configure();
            });
            importer.showDialog(this);
        } else if (id == R.id.btn_open_doc) {
            openDoc();
        } else if (id == R.id.layout_switch) {
            libSwitch.setChecked(!libSwitch.isChecked());
            if ("Y".equals(googleMapLibraryBean.useYn) && !libSwitch.isChecked()) {
                configureLibrary();
            }
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ManageLibraryManageGooglemapBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UI.addSystemWindowInsetToPadding(binding.getRoot(), true, true, true, true);
        Toolbar toolbar = binding.toolbar.toolbar;
        setSupportActionBar(toolbar);
        binding.toolbar.layoutMainLogo.setVisibility(View.GONE);
        if (savedInstanceState == null) {
            sc_id = getIntent().getStringExtra("sc_id");
            googleMapLibraryBean = getIntent().getParcelableExtra("google_map");
        } else {
            sc_id = savedInstanceState.getString("sc_id");
            googleMapLibraryBean = savedInstanceState.getParcelable("google_map");
        }

        getSupportActionBar().setTitle(R.string.common_word_googlemap_settings);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowTitleEnabled(true);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Intent intent = new Intent();
                googleMapLibraryBean.useYn = libSwitch.isChecked() ? "Y" : "N";
                googleMapLibraryBean.data = Helper.getText(editApiKey);
                intent.putExtra("google_map", googleMapLibraryBean);
                setResult(RESULT_OK, intent);
                if (Helper.getText(editApiKey).isEmpty() && libSwitch.isChecked()) {
                    bB.a(getApplicationContext(), Helper.getResString(R.string.manage_google_map_api_key_cant_be_empty), Toast.LENGTH_SHORT).show();
                } else {
                    finish();
                }
            }
        });
        LinearLayout switchLayout = binding.layoutSwitch;
        switchLayout.setOnClickListener(this);
        libSwitch = binding.libSwitch;
        editApiKey = binding.edApiKey;
        binding.tvApiKey.setText(Helper.getResString(R.string.design_library_firebase_title_api_key));
        binding.tvDesc.setText(Helper.getResString(R.string.design_library_google_maps_description_operate_normally));
        binding.tvEnable.setText(Helper.getResString(R.string.design_library_settings_title_enabled));
        Button btnImport = binding.btnImport;
        btnImport.setText(Helper.getResString(R.string.design_library_button_import_from_other_project));
        btnImport.setOnClickListener(this);
        Button btnOpenDoc = binding.btnOpenDoc;
        btnOpenDoc.setText(Helper.getResString(R.string.design_library_google_map_button_open_doc));
        btnOpenDoc.setOnClickListener(this);
        configure();
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        outState.putString("sc_id", sc_id);
        outState.putParcelable("google_map", googleMapLibraryBean);
        super.onSaveInstanceState(outState);
    }

    private void configureLibrary() {
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this);
        dialog.setTitle(R.string.common_word_warning);
        dialog.setIcon(R.drawable.delete_96);
        dialog.setMessage(R.string.design_library_message_confirm_uncheck_google_map);
        dialog.setCancelable(false);
        dialog.setPositiveButton(R.string.common_word_delete, (v, which) -> {
            libSwitch.setChecked(false);
            v.dismiss();
        });
        dialog.setNegativeButton(R.string.common_word_cancel, (v, which) -> {
            libSwitch.setChecked(true);
            v.dismiss();
        });
        dialog.show();
    }

    private void configure() {
        libSwitch.setChecked("Y".equals(googleMapLibraryBean.useYn));
        editApiKey.setText(googleMapLibraryBean.data);
    }
}