package com.besome.sketch.editor.makeblock;

import pro.sketchware.utility.UI;

import android.content.Intent;
import android.os.Bundle;
import android.util.Pair;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;

import com.besome.sketch.beans.ProjectFileBean;
import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import a.a.a.jC;
import a.a.a.UiUtils;
import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.databinding.MakeBlockBinding;

public class MakeBlockActivity extends BaseAppCompatActivity {

    private String sc_id;
    private ProjectFileBean project;
    private MoreBlockBuilderView makeBlock;

    private void goBackDialog() {
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this);
        dialog.setTitle(R.string.common_message_confirm);
        dialog.setIcon(R.drawable.exit_96);
        dialog.setMessage(R.string.logic_editor_more_block_dialog_description_goback);
        dialog.setPositiveButton(R.string.common_word_goback, (v, which) -> {
            if (!UiUtils.a()) {
                v.dismiss();
                finish();
            }

        });
        dialog.setNegativeButton(R.string.common_word_cancel, null);
        dialog.show();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isStoragePermissionGranted()) {
            finish();
            return;
        }

        MakeBlockBinding binding = MakeBlockBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UI.addSystemWindowInsetToPadding(binding.getRoot(), true, true, true, true);
        if (savedInstanceState == null) {
            sc_id = getIntent().getStringExtra("sc_id");
            project = getIntent().getParcelableExtra("project_file");
        } else {
            sc_id = savedInstanceState.getString("sc_id");
            project = savedInstanceState.getParcelable("project_file");
        }

        Toolbar toolbar = binding.toolbar.toolbar;
        setSupportActionBar(toolbar);
        binding.toolbar.layoutMainLogo.setVisibility(View.GONE);
        getSupportActionBar().setTitle(R.string.logic_editor_more_block_actionbar_title_create_more_block);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowTitleEnabled(true);
        toolbar.setNavigationOnClickListener(Helper.getBackPressedClickListener(this));
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (makeBlock.a()) {
                    finish();
                } else {
                    goBackDialog();
                }
            }
        });
        makeBlock = new MoreBlockBuilderView(this);
        makeBlock.setFuncNameValidator(jC.a(sc_id).a(project));
        binding.makeblockView.addView(this.makeBlock);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.moreblock_menu, menu);
        menu.findItem(R.id.moreblock_create).setTitle(R.string.common_word_create);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem menuItem) {
        if (menuItem.getItemId() == R.id.moreblock_create) {
            if (makeBlock.a()) return false;

            if (makeBlock.b()) {
                Intent intent = new Intent();
                Pair<String, String> blockInformation = makeBlock.getBlockInformation();
                intent.putExtra("block_name", blockInformation.first);
                intent.putExtra("block_spec", blockInformation.second);
                setResult(RESULT_OK, intent);
                finish();
                return true;
            }
        }

        return super.onOptionsItemSelected(menuItem);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isStoragePermissionGranted()) {
            finish();
            return;
        }
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        outState.putString("sc_id", sc_id);
        outState.putParcelable("project_file", project);
        super.onSaveInstanceState(outState);
    }
}