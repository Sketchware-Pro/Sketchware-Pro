package com.besome.sketch.editor.manage.view;

import android.content.Intent;
import android.os.Bundle;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.besome.sketch.beans.ProjectFileBean;
import com.besome.sketch.beans.ViewBean;
import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.ArrayList;

import a.a.a.YB;
import a.a.a.bB;
import a.a.a.rq;
import a.a.a.uq;
import a.a.a.wB;
import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.databinding.ManageScreenActivityAddTempBinding;

public class AddViewActivity extends BaseAppCompatActivity {

    public static final int REQUEST_CODE_EDIT = 265;
    public static final int REQUEST_CODE_ADD = 264;
    public static final int REQUEST_CODE_PRESET_SELECTION = 276;
    public static final int VIEW_TYPE_ACTIVITY = 0;
    public static final int VIEW_TYPE_FRAGMENT = 1;
    public static final int VIEW_TYPE_DIALOG_FRAGMENT = 2;
    public static final int VIEW_TYPE_BOTTOM_DIALOG_FRAGMENT = 3;
    private static final int FEATURE_TYPE_STATUS_BAR = 0;
    private static final int FEATURE_TYPE_TOOLBAR = 1;
    private static final int FEATURE_TYPE_DRAWER = 2;
    private static final int FEATURE_TYPE_FAB = 3;
    private YB nameValidator;
    private boolean featureStatusBar, featureToolbar, featureFab, featureDrawer;
    private int requestCode;
    private ProjectFileBean projectFileBean;
    private String presetName;
    private ArrayList<FeatureItem> featureItems;
    private FeaturesAdapter featuresAdapter;
    private ArrayList<String> screenNames;
    private ManageScreenActivityAddTempBinding binding;

    public final ActivityResultLauncher<Intent> presetSelectionLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    ProjectFileBean presetData = result.getData().getParcelableExtra("preset_data");
                    if (presetData != null) {
                        presetName = presetData.presetName;
                        initItem(presetData.options);
                        initializeItems();
                    }
                }
            });

    private void handleFeatureAnimation(FeatureItem featureItem) {
        int type = featureItem.type;
        switch (type) {
            case FEATURE_TYPE_STATUS_BAR -> {
                if (featureItem.isEnabled) {
                    resetTranslationY(binding.previewStatusbar);
                    if (featureToolbar) {
                        resetTranslationY(binding.previewToolbar);
                    }
                } else {
                    slideInVertically(binding.previewStatusbar);
                    if (featureToolbar) {
                        binding.previewToolbar.animate().translationY((float) -binding.previewStatusbar.getMeasuredHeight()).start();
                    } else {
                        slideOutPreviewToolbar();
                    }
                }
            }
            case FEATURE_TYPE_TOOLBAR -> {
                if (featureItem.isEnabled) {
                    if (!featureStatusBar) {
                        binding.previewToolbar.animate().translationY((float) -binding.previewStatusbar.getMeasuredHeight()).start();
                    } else {
                        resetTranslationY(binding.previewToolbar);
                    }
                } else if (!featureStatusBar) {
                    slideOutPreviewToolbar();
                } else {
                    slideInVertically(binding.previewToolbar);
                }
            }
            case FEATURE_TYPE_DRAWER -> {
                if (featureItem.isEnabled) {
                    resetTranslationX(binding.previewDrawer);
                } else {
                    slideOutHorizontally(binding.previewDrawer, "left");
                }
            }
            case FEATURE_TYPE_FAB -> {
                if (featureItem.isEnabled) {
                    resetTranslationX(binding.previewFab);
                } else {
                    slideOutHorizontally(binding.previewFab, "right");
                }
            }
        }
    }

    private boolean isValid(YB validator) {
        return validator.b();
    }

    private void slideOutHorizontally(View view, String direction) {
        if ("left".equals(direction)) {
            view.animate().translationX((float) -view.getMeasuredWidth()).start();
        } else {
            view.animate().translationX((float) view.getMeasuredWidth()).start();
        }
    }

    private void slideOutVertically(View view) {
        view.animate().translationY((float) view.getMeasuredHeight()).start();
    }

    private void slideOutPreviewToolbar() {
        binding.previewToolbar.animate().translationY((float) -(binding.previewStatusbar.getMeasuredHeight() + binding.previewToolbar.getMeasuredHeight())).start();
    }

    private void slideInVertically(View view) {
        view.animate().translationY((float) -view.getMeasuredHeight()).start();
    }

    private void disableDrawer() {
        for (int i = 0; i < featureItems.size(); i++) {
            FeatureItem item = featureItems.get(i);
            if (item.type == 2) {
                item.isEnabled = false;
                featuresAdapter.notifyItemChanged(i);
                break;
            }
        }
    }

    private void enableToolbar() {
        for (int i = 0; i < featureItems.size(); i++) {
            FeatureItem item = featureItems.get(i);
            if (item.type == 1) {
                item.isEnabled = true;
                featuresAdapter.notifyItemChanged(i);
                break;
            }
        }
    }

    private void resetTranslationX(View view) {
        view.animate().translationX(0.0F).start();
    }

    private void resetTranslationY(View view) {
        view.animate().translationY(0.0F).start();
    }

    private ArrayList<ViewBean> getPresetData(String presetName) {
        return rq.f(presetName);
    }

    private void initItem(int featureOptions) {
        featureToolbar = (featureOptions & ProjectFileBean.OPTION_ACTIVITY_TOOLBAR) == ProjectFileBean.OPTION_ACTIVITY_TOOLBAR;
        featureStatusBar = (featureOptions & ProjectFileBean.OPTION_ACTIVITY_FULLSCREEN) != ProjectFileBean.OPTION_ACTIVITY_FULLSCREEN;
        featureFab = (featureOptions & ProjectFileBean.OPTION_ACTIVITY_FAB) == ProjectFileBean.OPTION_ACTIVITY_FAB;
        featureDrawer = (featureOptions & ProjectFileBean.OPTION_ACTIVITY_DRAWER) == ProjectFileBean.OPTION_ACTIVITY_DRAWER;
    }

    private void initializeItems() {
        featureItems = new ArrayList<>();
        featureItems.add(new FeatureItem(0, R.drawable.ic_statusbar_color_48dp, "StatusBar", featureStatusBar));
        featureItems.add(new FeatureItem(1, R.drawable.ic_toolbar_color_48dp, "Toolbar", featureToolbar));
        featureItems.add(new FeatureItem(2, R.drawable.ic_drawer_color_48dp, "Drawer", featureDrawer));
        featureItems.add(new FeatureItem(3, R.drawable.fab_color, "FAB", featureFab));
        featuresAdapter.notifyDataSetChanged();
    }



    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ManageScreenActivityAddTempBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setTitle(R.string.assets_manager_add_new);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        Intent intent1 = getIntent();
        screenNames = intent1.getStringArrayListExtra("screen_names");
        requestCode = intent1.getIntExtra("request_code", REQUEST_CODE_ADD);
        projectFileBean = intent1.getParcelableExtra("project_file");
        if (projectFileBean != null) {
            binding.toolbar.setTitle(Helper.getResString(R.string.add_view_edit_view_title, projectFileBean.fileName));
        }

        featuresAdapter = new FeaturesAdapter();
        binding.featureTypes.setAdapter(featuresAdapter);

        binding.keyboardSettingsSelector.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.select_visible || checkedId == R.id.select_unspecified) {
                    resetTranslationY(binding.imgKeyboard);
                } else {
                    slideOutVertically(binding.imgKeyboard);
                }
            }
        });

        binding.viewTypeSelector.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                setManifestViewState(checkedId == R.id.select_activity);
            }
        });

        binding.btnSave.setOnClickListener(v -> {
            if (REQUEST_CODE_EDIT == requestCode) {
                handleEditFile();
            } else if (isValid(nameValidator)) {
                handleCreateFile();
            }
        });

        binding.btnCancel.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });

        if (requestCode == REQUEST_CODE_EDIT) {
            handleEditModeInitialization();
        } else {
            handleCreateModeInitialization();
        }
        setupDayDreamOptions();
        initializeItems();
    }

    private void setupDayDreamOptions() {
        String scId = extensions.anbui.daydream.configs.Configs.currentProjectID;
        if (scId == null || scId.isEmpty() || !extensions.anbui.daydream.settings.DayDreamProjectSettings.isEnableDayDream(scId)) {
            binding.lnDaydreamOptions.setVisibility(View.GONE);
            return;
        }
        binding.lnDaydreamOptions.setVisibility(View.VISIBLE);
        binding.lnEdgetoedge.setOnClickListener(v -> binding.edgetoedge.toggle());
        binding.lnWindowinsetshandling.setOnClickListener(v -> binding.windowinsetshandling.toggle());
        binding.lnDisableautomaticpermissionrequests.setOnClickListener(v -> binding.disableautomaticpermissionrequests.toggle());
        binding.lnContentprotection.setOnClickListener(v -> binding.swContentprotection.toggle());
        binding.lnImportshizuku.setOnClickListener(v -> binding.swImportshizuku.toggle());

        if (requestCode == REQUEST_CODE_EDIT && projectFileBean != null) {
            String filename = projectFileBean.fileName;
            binding.edgetoedge.setChecked(extensions.anbui.daydream.settings.DayDreamProjectSettings.isEnableEdgeToEdge(scId, filename));
            binding.windowinsetshandling.setChecked(extensions.anbui.daydream.settings.DayDreamProjectSettings.isEnableWindowInsetsHandling(scId, filename));
            binding.disableautomaticpermissionrequests.setChecked(extensions.anbui.daydream.settings.DayDreamProjectSettings.isDisableAutomaticPermissionRequests(scId, filename));
            binding.swContentprotection.setChecked(extensions.anbui.daydream.settings.DayDreamProjectSettings.isContentProtection(scId, filename));
            binding.swImportshizuku.setChecked(extensions.anbui.daydream.settings.DayDreamProjectSettings.isImportShizuku(scId, filename));
        }

        if (!(extensions.anbui.daydream.settings.DayDreamProjectSettings.isUseShizuku(scId)
                && extensions.anbui.daydream.library.LibraryUtils.isAllowUseShizuku(scId))) {
            binding.lnImportshizuku.setVisibility(View.GONE);
        }

        if (extensions.anbui.daydream.settings.DayDreamProjectSettings.isUniversalEdgeToEdge(scId)) {
            binding.edgetoedge.setChecked(true);
            binding.lnEdgetoedge.setEnabled(false);
            binding.lnEdgetoedge.setAlpha(0.5f);
        }
        if (extensions.anbui.daydream.settings.DayDreamProjectSettings.isUniversalWindowInsetsHandling(scId)) {
            binding.windowinsetshandling.setChecked(true);
            binding.lnWindowinsetshandling.setEnabled(false);
            binding.lnWindowinsetshandling.setAlpha(0.5f);
        }
        if (extensions.anbui.daydream.settings.DayDreamProjectSettings.isUniversalDisableAutomaticPermissionRequests(scId)) {
            binding.disableautomaticpermissionrequests.setChecked(true);
            binding.lnDisableautomaticpermissionrequests.setEnabled(false);
            binding.lnDisableautomaticpermissionrequests.setAlpha(0.5f);
        }
        if (extensions.anbui.daydream.settings.DayDreamProjectSettings.isUniversalContentProtection(scId)) {
            binding.swContentprotection.setChecked(true);
            binding.lnContentprotection.setEnabled(false);
            binding.lnContentprotection.setAlpha(0.5f);
        }
    }

    private void saveDayDreamOptions(String filename) {
        String scId = extensions.anbui.daydream.configs.Configs.currentProjectID;
        if (scId == null || scId.isEmpty() || !extensions.anbui.daydream.settings.DayDreamProjectSettings.isEnableDayDream(scId)) {
            return;
        }
        extensions.anbui.daydream.settings.DayDreamProjectSettings.setEnableEdgeToEdge(scId, filename, binding.edgetoedge.isChecked());
        extensions.anbui.daydream.settings.DayDreamProjectSettings.setEnableWindowInsetsHandling(scId, filename, binding.windowinsetshandling.isChecked());
        extensions.anbui.daydream.settings.DayDreamProjectSettings.setDisableAutomaticPermissionRequests(scId, filename, binding.disableautomaticpermissionrequests.isChecked());
        extensions.anbui.daydream.settings.DayDreamProjectSettings.setContentProtection(scId, filename, binding.swContentprotection.isChecked());
        extensions.anbui.daydream.settings.DayDreamProjectSettings.setImportShizuku(scId, filename, binding.swImportshizuku.isChecked());
    }

    private void handleEditFile() {
        int options = ProjectFileBean.OPTION_ACTIVITY_TOOLBAR;
        projectFileBean.orientation = getSelectedButtonIndex(binding.screenOrientationSelector);
        projectFileBean.keyboardSetting = getSelectedButtonIndex(binding.keyboardSettingsSelector);
        if (!featureToolbar) {
            options = 0;
        }
        if (!featureStatusBar) {
            options = options | ProjectFileBean.OPTION_ACTIVITY_FULLSCREEN;
        }
        if (featureFab) {
            options = options | ProjectFileBean.OPTION_ACTIVITY_FAB;
        }
        if (featureDrawer) {
            options = options | ProjectFileBean.OPTION_ACTIVITY_DRAWER;
        }
        projectFileBean.options = options;
        saveDayDreamOptions(projectFileBean.fileName);
        Intent intent = new Intent();
        intent.putExtra("project_file", projectFileBean);
        setResult(RESULT_OK, intent);
        bB.a(getApplicationContext(), getString(R.string.design_manager_message_edit_complete, new Object[0]), bB.TOAST_NORMAL).show();
        finish();
    }

    private void handleCreateFile() {
        String rawName = Helper.getText(binding.edName).trim();
        String suffix = getSuffix(binding.viewTypeSelector);
        if (!suffix.isEmpty() && rawName.endsWith(suffix)) {
            rawName = rawName.substring(0, rawName.length() - suffix.length());
        }
        String fileName = rawName + suffix;
        saveDayDreamOptions(fileName);
        ProjectFileBean projectFileBean = new ProjectFileBean(ProjectFileBean.PROJECT_FILE_TYPE_ACTIVITY, fileName, getSelectedButtonIndex(binding.screenOrientationSelector), getSelectedButtonIndex(binding.keyboardSettingsSelector), featureToolbar, !featureStatusBar, featureFab, featureDrawer);
        Intent intent = new Intent();
        intent.putExtra("project_file", projectFileBean);
        if (presetName != null) {
            intent.putExtra("preset_views", getPresetData(presetName));
        }
        setResult(RESULT_OK, intent);
        bB.a(getApplicationContext(), getString(R.string.design_manager_message_add_complete, new Object[0]), bB.TOAST_NORMAL).show();
        finish();
    }

    private void handleEditModeInitialization() {
        nameValidator = new YB(getApplicationContext(), binding.tiName, uq.b, new ArrayList<>(), projectFileBean.fileName);
        String displayName = projectFileBean.fileName;
        if (displayName.endsWith("_bottomdialog_fragment")) {
            displayName = displayName.substring(0, displayName.length() - "_bottomdialog_fragment".length());
        } else if (displayName.endsWith("_dialog_fragment")) {
            displayName = displayName.substring(0, displayName.length() - "_dialog_fragment".length());
        } else if (displayName.endsWith("_fragment")) {
            displayName = displayName.substring(0, displayName.length() - "_fragment".length());
        }
        binding.edName.setText(displayName);
        binding.edName.setEnabled(false);
        binding.edName.setBackgroundResource(R.color.transparent);
        initItem(projectFileBean.options);
        binding.addViewTypeSelectorLayout.setVisibility(View.GONE);
        if (projectFileBean.fileName.endsWith("_fragment")) {
            binding.viewOrientationSelectorLayout.setVisibility(View.GONE);
            binding.viewKeyboardSettingsSelectorLayout.setVisibility(View.GONE);
        }
        binding.screenOrientationSelector.check(binding.screenOrientationSelector.getChildAt(projectFileBean.orientation).getId());
        binding.keyboardSettingsSelector.check(binding.keyboardSettingsSelector.getChildAt(projectFileBean.keyboardSetting).getId());

        binding.imgKeyboard.post(() -> {
            if (binding.keyboardSettingsSelector.getCheckedButtonId() == R.id.select_hidden) {
                slideOutVertically(binding.imgKeyboard);
            }
        });
    }

    private void handleCreateModeInitialization() {
        featureToolbar = true;
        featureStatusBar = true;
        nameValidator = new YB(getApplicationContext(), binding.tiName, uq.b, screenNames);
    }


    private String getSuffix(MaterialButtonToggleGroup toggleGroup) {
        return switch (getSelectedButtonIndex(toggleGroup)) {
            case VIEW_TYPE_FRAGMENT -> "_fragment";
            case VIEW_TYPE_DIALOG_FRAGMENT -> "_dialog_fragment";
            case VIEW_TYPE_BOTTOM_DIALOG_FRAGMENT -> "_bottomdialog_fragment";
            default -> "";
        };
    }

    public int getSelectedButtonIndex(MaterialButtonToggleGroup toggleGroup) {
        for (int i = 0; i < toggleGroup.getChildCount(); i++) {
            var button = toggleGroup.getChildAt(i);
            if (toggleGroup.getCheckedButtonIds().contains(button.getId())) {
                return i;
            }
        }
        return -1;  // Return -1 if no button is selected
    }

    public void makeTransitionAnimation(LinearLayout linearLayout) {
        AutoTransition autoTransition = new AutoTransition();
        autoTransition.setDuration(200);
        TransitionManager.beginDelayedTransition(linearLayout, autoTransition);
    }

    private void setManifestViewState(boolean vis) {
        if (vis) {
            resetTranslationX(binding.viewOrientationSelectorLayout);
            resetTranslationX(binding.viewKeyboardSettingsSelectorLayout);
        } else {
            slideOutHorizontally(binding.viewOrientationSelectorLayout, "left");
            slideOutHorizontally(binding.viewKeyboardSettingsSelectorLayout, "left");
        }
    }

    private static class FeatureItem {
        public int type;
        public int previewImg;
        public String name;
        public boolean isEnabled;

        public FeatureItem(int type, int previewImg, String name, boolean isEnabled) {
            this.type = type;
            this.previewImg = previewImg;
            this.name = name;
            this.isEnabled = isEnabled;
        }
    }

    public class FeaturesAdapter extends RecyclerView.Adapter<FeaturesAdapter.ViewHolder> {
        public int layoutPosition = -1;
        public boolean isUpdatingAdapter;

        public FeaturesAdapter() {
        }

        @Override
        public int getItemCount() {
            return featureItems.size();
        }

        @Override
        public void onBindViewHolder(ViewHolder viewHolder, int position) {
            isUpdatingAdapter = true;
            FeatureItem featureItem = featureItems.get(position);
            viewHolder.iconImageView.setImageResource(featureItem.previewImg);
            viewHolder.nameTextView.setText(featureItem.name);
            viewHolder.featureCheckBox.setChecked(featureItem.isEnabled);

            switch (featureItem.type) {
                case FEATURE_TYPE_STATUS_BAR -> featureStatusBar = featureItem.isEnabled;
                case FEATURE_TYPE_TOOLBAR -> featureToolbar = featureItem.isEnabled;
                case FEATURE_TYPE_DRAWER -> featureDrawer = featureItem.isEnabled;
                case FEATURE_TYPE_FAB -> featureFab = featureItem.isEnabled;
            }

            if (featureFab || featureDrawer) {
                makeTransitionAnimation(binding.parentLayout);
                binding.fabDrawerTipView.setVisibility(View.VISIBLE);
            }

            handleFeatureAnimation(featureItem);
            isUpdatingAdapter = false;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(ViewGroup var1, int var2) {
            View var3 = wB.a(var1.getContext(), R.layout.manage_screen_activity_add_feature_item);
            var3.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return new ViewHolder(var3);
        }

        public class ViewHolder extends RecyclerView.ViewHolder {

            public ImageView iconImageView;
            public TextView nameTextView;
            public CheckBox featureCheckBox;

            public ViewHolder(View var2) {
                super(var2);
                iconImageView = var2.findViewById(R.id.img_icon);
                nameTextView = var2.findViewById(R.id.tv_name);
                featureCheckBox = var2.findViewById(R.id.checkbox);
                featureCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    if (!isUpdatingAdapter) {
                        layoutPosition = getLayoutPosition();
                        FeatureItem item = featureItems.get(layoutPosition);
                        item.isEnabled = isChecked;
                        if (item.type == FEATURE_TYPE_DRAWER) {
                            if (item.isEnabled) {
                                enableToolbar();
                            }
                        } else if (item.type == FEATURE_TYPE_TOOLBAR) {
                            if (!item.isEnabled) {
                                disableDrawer();
                            }
                        }
                        notifyItemChanged(layoutPosition);
                    }
                });
            }
        }
    }
}
