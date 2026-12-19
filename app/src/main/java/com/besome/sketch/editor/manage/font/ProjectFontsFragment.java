package com.besome.sketch.editor.manage.font;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.besome.sketch.beans.ProjectResourceBean;
import com.besome.sketch.editor.manage.common.AddResourceActivity;
import com.besome.sketch.editor.manage.common.ResourceType;
import com.google.android.material.tabs.TabLayout;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.stream.Collectors;

import a.a.a.jC;
import a.a.a.oB;
import a.a.a.qA;

import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.databinding.FrManageFontProjectBinding;
import pro.sketchware.databinding.ManageFontBinding;
import pro.sketchware.databinding.ManageFontListItemBinding;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.FilePathUtil;
import pro.sketchware.utility.FontUtil;
import pro.sketchware.utility.SketchwareUtil;

public class ProjectFontsFragment extends qA {

    public String sc_id;
    public boolean isSelecting = false;
    public String dirPath = "";
    public oB oB;
    public ArrayList<ProjectResourceBean> projectResourceBeans;
    private FrManageFontProjectBinding binding;
    private fontAdapter adapter;
    private resFontAdapter resAdapter;
    private ManageFontBinding actBinding;

    private String resFontDir = "";
    private ArrayList<String> resFontNames = new ArrayList<>();
    private final HashSet<String> selectedResFonts = new HashSet<>();
    public boolean isResFontTab = false;

    private final ActivityResultLauncher<Intent> addFontLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    ProjectResourceBean resourceBean = result.getData().getParcelableExtra("resource_bean");
                    if (resourceBean != null) {
                        projectResourceBeans.add(resourceBean);
                        if (adapter != null) {
                            adapter.notifyDataSetChanged();
                        }
                        toggleEmptyStateVisibility();
                        if (getActivity() instanceof ManageFontActivity) {
                            ((ManageFontActivity) getActivity()).collectionFontsFragment.loadProjectResources();
                        }
                        SketchwareUtil.toast(Helper.getResString(R.string.design_manager_message_add_complete));
                    }
                }
            });

    private final ActivityResultLauncher<Intent> addResFontLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    loadResFonts();
                }
            });

    public String getResourceFilePath(ProjectResourceBean resourceBean) {
        String resFullName = resourceBean.resFullName;
        resFullName = resFullName.substring(resFullName.lastIndexOf("."));
        return dirPath +
                File.separator +
                resourceBean.resName +
                resFullName;
    }

    public String getFilePath(String resFullName) {
        return dirPath +
                File.separator +
                resFullName;
    }

    public void importFont(String sourcePath, String destPath) {
        FileUtil.copyFile(sourcePath, destPath);
    }

    public void handleResourceImport(ArrayList<ProjectResourceBean> resourceBeans) {
        ArrayList<ProjectResourceBean> newResourceBeans = new ArrayList<>();
        ArrayList<String> unavailableResourceNames = new ArrayList<>();

        for (ProjectResourceBean resourceBean : resourceBeans) {
            String resourceName = resourceBean.resName;
            if (isResourceNameExist(resourceName)) {
                unavailableResourceNames.add(resourceName);
            } else {
                ProjectResourceBean newResource = new ProjectResourceBean(
                        ProjectResourceBean.PROJECT_RES_TYPE_FILE,
                        resourceName,
                        resourceBean.resFullName
                );
                newResource.isNew = true;
                newResourceBeans.add(newResource);
            }
        }

        if (!unavailableResourceNames.isEmpty()) {
            String unavailableMessage = Helper.getResString(R.string.common_message_name_unavailable);
            String unavailableList = String.join(", ", unavailableResourceNames);
            String message = unavailableMessage + "\n[" + unavailableList + "]";
            SketchwareUtil.toast(message);
        } else {
            SketchwareUtil.toast(Helper.getResString(R.string.design_manager_message_import_complete));
            projectResourceBeans.addAll(newResourceBeans);
            adapter.notifyDataSetChanged();
        }

        toggleEmptyStateVisibility();
    }

    public void setSelectingMode(boolean state) {
        isSelecting = state;
        requireActivity().invalidateOptionsMenu();
        ((ManageFontActivity) requireActivity()).changeFabState(!state);

        actBinding.layoutBtnGroup.animate().translationY(isSelecting ? 0F : 400F).setDuration(200L).start();
        actBinding.layoutBtnGroup.setVisibility(isSelecting ? View.VISIBLE : View.GONE);

        if (!isSelecting) {
            projectResourceBeans.forEach(bean -> bean.isSelected = false);
            selectedResFonts.clear();
        }

        adapter.notifyDataSetChanged();
        if (resAdapter != null) {
            resAdapter.notifyDataSetChanged();
        }
    }

    public boolean isResourceNameExist(String resourceName) {
        return projectResourceBeans.stream()
                .anyMatch(bean -> bean.resName.equals(resourceName));
    }

    public final ArrayList<String> getResourceNames() {
        return projectResourceBeans.stream()
                .map(bean -> bean.resName)
                .collect(Collectors.toCollection(() -> {
                    ArrayList<String> list = new ArrayList<>();
                    list.add("app_icon");
                    return list;
                }));
    }

    public ArrayList<ProjectResourceBean> getProjectResourceBeans() {
        return projectResourceBeans;
    }

    public void processResources() {
        if (projectResourceBeans == null) {
            return;
        }

        for (ProjectResourceBean resourceBean : projectResourceBeans) {
            if (resourceBean.isNew) {
                try {
                    importFont(resourceBean.resFullName, getResourceFilePath(resourceBean));
                } catch (Exception ignored) {
                }
            }
        }

        for (int i = 0; i < projectResourceBeans.size(); i++) {
            ProjectResourceBean resourceBean = projectResourceBeans.get(i);
            if (resourceBean.isNew) {
                String fileExtension = resourceBean.resFullName.substring(resourceBean.resFullName.lastIndexOf("."));
                String newFileName = resourceBean.resName + fileExtension;
                resourceBean = new ProjectResourceBean(
                        ProjectResourceBean.PROJECT_RES_TYPE_FILE,
                        resourceBean.resName,
                        newFileName
                );
                projectResourceBeans.set(i, resourceBean);
            }
        }

        jC.d(sc_id).a(projectResourceBeans);
        jC.d(sc_id).y();
        jC.a(sc_id).a(jC.d(sc_id));
        jC.a(sc_id).k();
    }

    public final void toggleEmptyStateVisibility() {
        updateTabVisibility();
    }

    private void updateTabVisibility() {
        if (binding == null) {
            return;
        }

        binding.assetContent.setVisibility(isResFontTab ? View.GONE : View.VISIBLE);
        binding.resContent.setVisibility(isResFontTab ? View.VISIBLE : View.GONE);

        if (isResFontTab) {
            if (resFontNames.isEmpty()) {
                binding.resTvGuide.setVisibility(View.VISIBLE);
                binding.resFontList.setVisibility(View.GONE);
            } else {
                binding.resTvGuide.setVisibility(View.GONE);
                binding.resFontList.setVisibility(View.VISIBLE);
            }
        } else if (projectResourceBeans.isEmpty()) {
            binding.tvGuide.setVisibility(View.VISIBLE);
            binding.fontList.setVisibility(View.GONE);
        } else {
            binding.tvGuide.setVisibility(View.GONE);
            binding.fontList.setVisibility(View.VISIBLE);
        }
    }

    public void toFontActivity() {
        Intent intent = new Intent(requireContext(), AddResourceActivity.class);
        intent.putExtra(ResourceType.EXTRA_RESOURCE_TYPE, ResourceType.FONT.name());
        intent.putExtra("sc_id", sc_id);
        intent.putStringArrayListExtra("font_names", getResourceNames());
        addFontLauncher.launch(intent);
    }

    public void loadResFonts() {
        resFontNames = FontUtil.listResFontNames(sc_id);
        selectedResFonts.clear();
        if (resAdapter != null) {
            resAdapter.notifyDataSetChanged();
        }
        updateTabVisibility();
    }

    public File findResFontFile(String fontName) {
        File fontDir = new File(resFontDir);
        File[] files = fontDir.listFiles();
        if (files == null) {
            return null;
        }
        for (File file : files) {
            if (!file.isFile()) {
                continue;
            }
            String name = file.getName();
            int dot = name.lastIndexOf('.');
            if (dot <= 0) {
                continue;
            }
            if (!FontUtil.isFontExtension(name.substring(dot + 1).toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (name.substring(0, dot).equalsIgnoreCase(fontName)) {
                return file;
            }
        }
        return null;
    }

    public void toResFontActivity() {
        Intent intent = new Intent(requireContext(), AddResourceActivity.class);
        intent.putExtra(ResourceType.EXTRA_RESOURCE_TYPE, ResourceType.FONT.name());
        intent.putExtra("sc_id", sc_id);
        intent.putStringArrayListExtra("font_names", new ArrayList<>(resFontNames));
        intent.putExtra("res_font_dir", resFontDir);
        addResFontLauncher.launch(intent);
    }

    public ArrayList<ProjectResourceBean> getResFontBeans() {
        ArrayList<ProjectResourceBean> beans = new ArrayList<>();
        File fontDir = new File(resFontDir);
        File[] files = fontDir.listFiles();
        if (files != null) {
            for (File file : files) {
                String name = file.getName();
                int dot = name.lastIndexOf('.');
                if (dot <= 0 || !file.isFile()) {
                    continue;
                }
                if (FontUtil.isFontExtension(name.substring(dot + 1).toLowerCase(Locale.ROOT))) {
                    beans.add(new ProjectResourceBean(
                            ProjectResourceBean.PROJECT_RES_TYPE_FILE,
                            name.substring(0, dot),
                            file.getAbsolutePath()
                    ));
                }
            }
        }
        return beans;
    }

    public void handleResFontImport(ArrayList<ProjectResourceBean> resourceBeans) {
        if (resourceBeans == null || resourceBeans.isEmpty()) {
            return;
        }

        File fontDir = new File(resFontDir);
        if (!fontDir.exists() && !fontDir.mkdirs()) {
            SketchwareUtil.toastError("Couldn't create res/font folder");
            return;
        }

        int importedCount = 0;
        int conflictCount = 0;
        int failedCount = 0;
        int unsupportedCount = 0;
        for (ProjectResourceBean resourceBean : resourceBeans) {
            if (findResFontFile(resourceBean.resName) != null) {
                conflictCount++;
                continue;
            }

            String extension = FileUtil.getFileExtension(resourceBean.resFullName).toLowerCase(Locale.ROOT);
            if (extension.isEmpty()) {
                extension = "ttf";
            }
            if (!FontUtil.isFontExtension(extension)) {
                unsupportedCount++;
                Log.e("ProjectFontsFragment", "Unsupported font extension for res/font import: " + resourceBean.resFullName);
                continue;
            }
            File destination = new File(fontDir, resourceBean.resName + "." + extension);
            if (FileUtil.copyFileChecked(resourceBean.resFullName, destination.getAbsolutePath())) {
                importedCount++;
            } else {
                failedCount++;
                Log.e("ProjectFontsFragment", "Failed to import font to res/font: " + destination);
            }
        }

        if (failedCount > 0 || unsupportedCount > 0) {
            String message = importedCount > 0
                    ? "Imported " + importedCount + " font(s); " + (failedCount + unsupportedCount) + " failed or unsupported"
                    : "Couldn't import font(s) to res/font (" + (failedCount + unsupportedCount) + " failed or unsupported)";
            SketchwareUtil.toastError(message);
        } else if (importedCount == 0 && conflictCount > 0) {
            SketchwareUtil.toast(Helper.getResString(R.string.common_message_name_unavailable));
        } else if (importedCount > 0) {
            SketchwareUtil.toast(Helper.getResString(R.string.design_manager_message_import_complete));
        }

        loadResFonts();
    }

    @Override
    public void onActivityCreated(Bundle bundle) {
        super.onActivityCreated(bundle);
        oB = new oB();
        oB.f(dirPath);
        projectResourceBeans = new ArrayList<>();
        if (bundle == null) {
            sc_id = requireActivity().getIntent().getStringExtra("sc_id");
            dirPath = jC.d(sc_id).j();
            ArrayList<ProjectResourceBean> resourceBeans = jC.d(sc_id).d;
            if (resourceBeans != null) {
                projectResourceBeans.addAll(resourceBeans);
            }
        } else {
            sc_id = bundle.getString("sc_id");
            dirPath = bundle.getString("dir_path");
            projectResourceBeans = bundle.getParcelableArrayList("fonts");
        }

        resFontDir = new FilePathUtil().getPathResourceFont(sc_id);
        loadResFonts();

        adapter.notifyDataSetChanged();
        toggleEmptyStateVisibility();
    }



    @Override
    public void onConfigurationChanged(@NonNull Configuration configuration) {
        super.onConfigurationChanged(configuration);
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
        super.onCreateOptionsMenu(menu, menuInflater);
        menuInflater.inflate(R.menu.manage_font_menu, menu);
        menu.findItem(R.id.menu_font_delete).setVisible(!isSelecting);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater layoutInflater, ViewGroup root, Bundle bundle) {

        binding = FrManageFontProjectBinding.inflate(layoutInflater, root, false);

        setHasOptionsMenu(true);

        actBinding = ((ManageFontActivity) requireActivity()).binding;
        actBinding.btnCancel.setOnClickListener(view -> setSelectingMode(false));
        actBinding.btnDelete.setOnClickListener(view -> {
            if (isSelecting) {

                if (isResFontTab) {
                    for (String name : new ArrayList<>(selectedResFonts)) {
                        File fontFile = findResFontFile(name);
                        if (fontFile != null) {
                            fontFile.delete();
                        }
                    }
                    loadResFonts();
                } else {
                    for (int i = projectResourceBeans.size() - 1; i >= 0; i--) {
                        if (projectResourceBeans.get(i).isSelected) {
                            projectResourceBeans.remove(i);
                        }
                    }
                }

                setSelectingMode(false);
                toggleEmptyStateVisibility();
                SketchwareUtil.toast(Helper.getResString(R.string.common_message_complete_delete));
                ((ManageFontActivity) requireActivity()).changeFabState(true);
            }
        });

        binding.fontList.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new fontAdapter();
        binding.fontList.setAdapter(adapter);

        binding.fontList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                if (dy > 2) {
                    if (actBinding.fab.isEnabled()) {
                        actBinding.fab.hide();
                    }
                } else if (dy < -2) {
                    if (actBinding.fab.isEnabled()) {
                        actBinding.fab.show();
                    }
                }
            }
        });

        binding.resFontList.setLayoutManager(new LinearLayoutManager(requireContext()));
        resAdapter = new resFontAdapter();
        binding.resFontList.setAdapter(resAdapter);

        binding.resFontList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                if (dy > 2) {
                    if (actBinding.fab.isEnabled()) {
                        actBinding.fab.hide();
                    }
                } else if (dy < -2) {
                    if (actBinding.fab.isEnabled()) {
                        actBinding.fab.show();
                    }
                }
            }
        });

        binding.fontTabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                isResFontTab = tab.getPosition() == 1;
                if (isResFontTab) {
                    loadResFonts();
                } else {
                    updateTabVisibility();
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        actBinding.fab.setVisibility(View.VISIBLE);
        actBinding.fab.setOnClickListener(view -> {
            setSelectingMode(false);
            if (isResFontTab) {
                toResFontActivity();
            } else {
                toFontActivity();
            }
        });

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (binding != null) {
            binding.fontList.setAdapter(null);
            binding.resFontList.setAdapter(null);
        }
        binding = null;
        actBinding = null;
        resAdapter = null;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_font_delete) {
            setSelectingMode(!isSelecting);
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onSaveInstanceState(Bundle bundle) {
        bundle.putString("sc_id", sc_id);
        bundle.putString("dir_path", dirPath);
        bundle.putParcelableArrayList("fonts", projectResourceBeans);
        super.onSaveInstanceState(bundle);
    }

    public class fontAdapter extends RecyclerView.Adapter<fontAdapter.ViewHolder> {
        public int selectedPosition;

        public fontAdapter() {
            selectedPosition = -1;
        }

        @Override
        public int getItemCount() {
            return projectResourceBeans.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ProjectResourceBean resource = projectResourceBeans.get(position);

            if (isSelecting) {
                holder.binding.imgFont.setVisibility(View.GONE);
                holder.binding.deleteImgContainer.setVisibility(View.VISIBLE);
            } else {
                holder.binding.imgFont.setVisibility(View.VISIBLE);
                holder.binding.deleteImgContainer.setVisibility(View.GONE);
            }

            if (resource.isSelected) {
                holder.binding.imgDelete.setImageResource(R.drawable.ic_checkmark_green_48dp);
            } else {
                holder.binding.imgDelete.setImageResource(R.drawable.ic_trashcan_white_48dp);
            }

            holder.binding.chkSelect.setChecked(resource.isSelected);

            holder.binding.tvFontName.setText(resource.resName + ".ttf");

            String fontPath;
            if (resource.isNew) {
                fontPath = resource.resFullName;
            } else {
                fontPath = getResourceFilePath(resource);
            }

            try {
                holder.binding.tvFontPreview.setTypeface(Typeface.createFromFile(fontPath));
            } catch (Exception ignored) {
            }
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ManageFontListItemBinding binding = ManageFontListItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(binding);
        }

        public class ViewHolder extends RecyclerView.ViewHolder {
            public ManageFontListItemBinding binding;

            public ViewHolder(ManageFontListItemBinding binding) {
                super(binding.getRoot());
                this.binding = binding;

                binding.tvFontPreview.setText(Helper.getResString(R.string.common_word_preview));
                binding.chkSelect.setVisibility(View.GONE);

                binding.layoutItem.setOnClickListener(view -> {
                    selectedPosition = getLayoutPosition();

                    if (isSelecting) {
                        boolean newState = !binding.chkSelect.isChecked();
                        binding.chkSelect.setChecked(newState);
                        projectResourceBeans.get(selectedPosition).isSelected = newState;
                        notifyItemChanged(selectedPosition);
                    } else {
                        importFont(projectResourceBeans.get(getLayoutPosition()).resFullName, getResourceFilePath(projectResourceBeans.get(getLayoutPosition())));
                    }
                });

                binding.layoutItem.setOnLongClickListener(view -> {
                    setSelectingMode(true);
                    selectedPosition = getLayoutPosition();

                    boolean newState = !binding.chkSelect.isChecked();
                    binding.chkSelect.setChecked(newState);
                    projectResourceBeans.get(selectedPosition).isSelected = newState;

                    return false;
                });
            }
        }
    }

    public class resFontAdapter extends RecyclerView.Adapter<resFontAdapter.ViewHolder> {
        public int selectedPosition;

        public resFontAdapter() {
            selectedPosition = -1;
        }

        @Override
        public int getItemCount() {
            return resFontNames.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String fontName = resFontNames.get(position);
            boolean selected = selectedResFonts.contains(fontName);

            if (isSelecting) {
                holder.binding.imgFont.setVisibility(View.GONE);
                holder.binding.deleteImgContainer.setVisibility(View.VISIBLE);
            } else {
                holder.binding.imgFont.setVisibility(View.VISIBLE);
                holder.binding.deleteImgContainer.setVisibility(View.GONE);
            }

            if (selected) {
                holder.binding.imgDelete.setImageResource(R.drawable.ic_checkmark_green_48dp);
            } else {
                holder.binding.imgDelete.setImageResource(R.drawable.ic_trashcan_white_48dp);
            }

            holder.binding.chkSelect.setChecked(selected);
            holder.binding.tvFontName.setText(fontName);

            holder.binding.tvFontPreview.setTypeface(Typeface.DEFAULT);
            File fontFile = findResFontFile(fontName);
            if (fontFile != null) {
                try {
                    holder.binding.tvFontPreview.setTypeface(Typeface.createFromFile(fontFile));
                } catch (Exception ignored) {
                }
            }
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ManageFontListItemBinding itemBinding = ManageFontListItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        public class ViewHolder extends RecyclerView.ViewHolder {
            public ManageFontListItemBinding binding;

            public ViewHolder(ManageFontListItemBinding binding) {
                super(binding.getRoot());
                this.binding = binding;

                binding.tvFontPreview.setText(Helper.getResString(R.string.common_word_preview));
                binding.chkSelect.setVisibility(View.GONE);

                binding.layoutItem.setOnClickListener(view -> {
                    selectedPosition = getLayoutPosition();

                    if (isSelecting) {
                        String fontName = resFontNames.get(selectedPosition);
                        boolean newState = !binding.chkSelect.isChecked();
                        binding.chkSelect.setChecked(newState);
                        if (newState) {
                            selectedResFonts.add(fontName);
                        } else {
                            selectedResFonts.remove(fontName);
                        }
                        notifyItemChanged(selectedPosition);
                    }
                });

                binding.layoutItem.setOnLongClickListener(view -> {
                    setSelectingMode(true);
                    selectedPosition = getLayoutPosition();

                    String fontName = resFontNames.get(selectedPosition);
                    boolean newState = !selectedResFonts.contains(fontName);
                    if (newState) {
                        selectedResFonts.add(fontName);
                    } else {
                        selectedResFonts.remove(fontName);
                    }
                    binding.chkSelect.setChecked(newState);

                    return true;
                });
            }
        }
    }

}
