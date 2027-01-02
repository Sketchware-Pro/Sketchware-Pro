package com.besome.sketch.adapters;

import pro.sketchware.utility.UI;

import android.app.Activity;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.besome.sketch.export.ExportProjectActivity;
import com.besome.sketch.lib.ui.LoadingDialog;
import com.besome.sketch.projects.MyProjectSettingActivity;
import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

import a.a.a.DB;
import a.a.a.lC;
import a.a.a.UiUtils;
import a.a.a.wq;
import a.a.a.MapUtils;
import mod.hey.studios.project.ProjectSettingsDialog;
import mod.hey.studios.project.backup.BackupRestoreManager;
import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.activities.main.fragments.projects.ProjectsFragment;
import pro.sketchware.databinding.BottomSheetProjectOptionsBinding;
import pro.sketchware.databinding.MyprojectsItemBinding;

public class ProjectsAdapter extends ListAdapter<HashMap<String, Object>, ProjectsAdapter.ProjectViewHolder> {
    private static final Object REFRESH_ITEMS = new Object();
    private static final DiffUtil.ItemCallback<HashMap<String, Object>> DIFF_CALLBACK = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull HashMap<String, Object> oldItem, @NonNull HashMap<String, Object> newItem) {
            String oldScId = MapUtils.c(oldItem, "sc_id");
            String newScId = MapUtils.c(newItem, "sc_id");
            return oldScId.equalsIgnoreCase(newScId);
        }

        @Override
        public boolean areContentsTheSame(@NonNull HashMap<String, Object> oldItem, @NonNull HashMap<String, Object> newItem) {
            for (String key : Arrays.asList("my_app_name", "my_ws_name", "sc_ver_name", "sc_ver_code", "my_sc_pkg_name")) {
                if (!MapUtils.c(oldItem, key).equals(MapUtils.c(newItem, key))) {
                    return false;
                }
            }
            boolean oldCustomIcon = MapUtils.a(oldItem, "custom_icon");
            boolean newCustomIcon = MapUtils.a(newItem, "custom_icon");
            return oldCustomIcon == newCustomIcon;
        }
    };

    private final ProjectsFragment projectsFragment;
    private final Activity activity;
    private final DB preference;
    private List<HashMap<String, Object>> allProjects;
    private String filterQuery = "";

    public ProjectsAdapter(ProjectsFragment projectsFragment, List<HashMap<String, Object>> allProjects) {
        super(DIFF_CALLBACK);
        this.projectsFragment = projectsFragment;
        activity = projectsFragment.requireActivity();
        this.allProjects = allProjects;
        preference = new DB(activity, "project");
    }

    public void setAllProjects(List<HashMap<String, Object>> projects) {
        allProjects = projects;
        filterQuery = "";
        submitList(new ArrayList<>(projects), this::refreshItems);
    }

    public void filterData(String query) {
        filterQuery = query;
        List<HashMap<String, Object>> newProjects;
        if (query.isEmpty()) {
            newProjects = new ArrayList<>(allProjects);
        } else {
            newProjects = new ArrayList<>();
            for (HashMap<String, Object> project : allProjects) {
                if (matchesQuery(project, query)) {
                    newProjects.add(project);
                }
            }
        }
        submitList(newProjects, this::refreshItems);
    }

    // A diff may move items without re-binding them, but the item UI (rounded
    // shape, pin icon) depends on the position and on state outside the item,
    // so re-bind the visible items once the submitted list commits. The payload
    // keeps the rebind in place so rows with no changes do not play the
    // RecyclerView change animation.
    public void refreshItems() {
        notifyItemRangeChanged(0, getCurrentList().size(), REFRESH_ITEMS);
    }

    private boolean matchesQuery(HashMap<String, Object> projectMap, String searchQuery) {
        searchQuery = searchQuery.toLowerCase();
        for (String key : Arrays.asList("sc_id", "my_ws_name", "my_app_name", "my_sc_pkg_name")) {
            if (MapUtils.c(projectMap, key).toLowerCase().contains(searchQuery)) {
                return true;
            }
        }
        return false;
    }

    @DrawableRes
    public static <T> int getShapedBackgroundForList(List<T> list, int position) {
        if (list.size() == 1) {
            return R.drawable.project_item_shape_alone;
        } else if (position == 0) {
            return R.drawable.project_item_shape_top;
        } else if (position == list.size() - 1) {
            return R.drawable.project_item_shape_bottom;
        } else {
            return R.drawable.project_item_shape_middle;
        }
    }

    @Override
    public void onBindViewHolder(@NonNull ProjectViewHolder holder, int position) {
        holder.itemView.setBackgroundResource(getShapedBackgroundForList(getCurrentList(), position));
        HashMap<String, Object> projectMap = getCurrentList().get(position);
        String scId = MapUtils.c(projectMap, "sc_id");

        holder.binding.imgIcon.setImageResource(R.drawable.default_icon);

        if (MapUtils.c(projectMap, "sc_ver_code").isEmpty()) {
            projectMap.put("sc_ver_code", "1");
            projectMap.put("sc_ver_name", "1.0");
            lC.b(scId, projectMap);
        }

        if (MapUtils.b(projectMap, "sketchware_ver") <= 0) {
            projectMap.put("sketchware_ver", 61);
            lC.b(scId, projectMap);
        }

        if (MapUtils.a(projectMap, "custom_icon")) {
            String iconFolder = wq.e() + File.separator + scId;
            File iconFile = new File(iconFolder, "icon.png");
            if (iconFile.exists()) {
                if (!activity.isFinishing() && !activity.isDestroyed()) {
                    Glide.with(activity)
                            .load(iconFile)
                            .signature(new ObjectKey(iconFile.lastModified()))
                            .placeholder(R.drawable.default_icon)
                            .error(R.drawable.default_icon)
                            .into(holder.binding.imgIcon);
                } else {
                    holder.binding.imgIcon.setImageResource(R.drawable.default_icon);
                }
            } else {
                if (!activity.isFinishing() && !activity.isDestroyed()) {
                    Glide.with(activity).clear(holder.binding.imgIcon);
                }
                holder.binding.imgIcon.setImageResource(R.drawable.default_icon);
            }
        } else {
            if (!activity.isFinishing() && !activity.isDestroyed()) {
                Glide.with(activity).clear(holder.binding.imgIcon);
            }
            holder.binding.imgIcon.setImageResource(R.drawable.default_icon);
        }

        if (isPinned(projectMap)) {
            holder.binding.imgPin.setVisibility(View.VISIBLE);
        } else {
            holder.binding.imgPin.setVisibility(View.INVISIBLE);

        }

        String version = " - " + MapUtils.c(projectMap, "sc_ver_name") + " (" + MapUtils.c(projectMap, "sc_ver_code") + ")";
        holder.binding.appName.setText(MapUtils.c(projectMap, "my_ws_name") + version);
        holder.binding.projectName.setText(MapUtils.c(projectMap, "my_app_name"));
        holder.binding.packageName.setText(MapUtils.c(projectMap, "my_sc_pkg_name"));
        holder.binding.tvPublished.setVisibility(View.VISIBLE);
        holder.binding.tvPublished.setText(scId);
        holder.itemView.setTag("custom");

        holder.binding.getRoot().setOnClickListener(v -> {
            if (!UiUtils.a()) {
                projectsFragment.toDesignActivity(scId);
            }
        });

        View.OnClickListener showProjectSettingsDialog = v -> {
            UiUtils.a(v);
            int currentPosition = holder.getAbsoluteAdapterPosition();
            if (currentPosition != RecyclerView.NO_POSITION) {
                showProjectOptionsBottomSheet(projectMap, currentPosition);
            }
        };

        holder.binding.expand.setOnClickListener(showProjectSettingsDialog);
        holder.binding.imgIcon.setOnClickListener(v -> toProjectSettingOrRequestPermission(projectMap, position));
        holder.binding.getRoot().setOnLongClickListener(v -> {
            showProjectOptionsBottomSheet(projectMap, holder.getAbsoluteAdapterPosition());
            return true;
        });
    }

    @Override
    public void onBindViewHolder(@NonNull ProjectViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (!payloads.isEmpty() && payloads.contains(REFRESH_ITEMS)) {
            onBindViewHolder(holder, position);
            return;
        }
        super.onBindViewHolder(holder, position, new ArrayList<>());
    }

    @NonNull
    @Override
    public ProjectViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        MyprojectsItemBinding binding = MyprojectsItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ProjectViewHolder(binding);
    }

    private void deleteProject(HashMap<String, Object> projectMap, int position) {
        LoadingDialog progressDialog = new LoadingDialog(activity);
        progressDialog.show();

        String scId = MapUtils.c(projectMap, "sc_id");
        new Thread(() -> {
            lC.a(activity, scId);
            activity.runOnUiThread(() -> {
                progressDialog.dismiss();
                allProjects.removeIf(item -> scId.equals(MapUtils.c(item, "sc_id")));
                // Resubmit with the active query so the displayed rows stay
                // filtered while the disk reload is pending.
                filterData(filterQuery);
                projectsFragment.refreshProjectsList();
            });
        }).start();
    }

    private void toProjectSettingOrRequestPermission(HashMap<String, Object> project, int index) {
        Intent intent = new Intent(activity, MyProjectSettingActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("sc_id", MapUtils.c(project, "sc_id"));
        intent.putExtra("is_update", true);
        intent.putExtra("index", index);
        projectsFragment.openProjectSettings.launch(intent);
    }

    private void showProjectSettingDialog(HashMap<String, Object> project) {
        new ProjectSettingsDialog(activity, MapUtils.c(project, "sc_id")).show();
    }

    private void backupProject(HashMap<String, Object> project) {
        String scId = MapUtils.c(project, "sc_id");
        String appName = MapUtils.c(project, "my_ws_name");
        new BackupRestoreManager(activity).backup(scId, appName);
    }

    private void toExportProjectActivity(HashMap<String, Object> project) {
        Intent intent = new Intent(activity, ExportProjectActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("sc_id", MapUtils.c(project, "sc_id"));
        activity.startActivity(intent);
    }

    private void changePinState(HashMap<String, Object> projectMap) {
        if (isPinned(projectMap)) {
            preference.a("pinnedProject", "-1", true);
        } else {
            preference.a("pinnedProject", MapUtils.c(projectMap, "sc_id"), true);
        }
        projectsFragment.refreshProjectsList();
    }

    private boolean isPinned(HashMap<String, Object> projectMap) {
        return Objects.equals(MapUtils.c(projectMap, "sc_id"), preference.a("pinnedProject", "-1"));
    }

    private void showProjectOptionsBottomSheet(HashMap<String, Object> projectMap, int position) {
        BottomSheetDialog projectOptionsBSD = new BottomSheetDialog(activity);
        BottomSheetProjectOptionsBinding binding = BottomSheetProjectOptionsBinding.inflate(LayoutInflater.from(activity));
        projectOptionsBSD.setContentView(binding.getRoot());
        UI.addSystemWindowInsetToPadding(binding.getRoot(), true, true, true, false);

        binding.title.setText(MapUtils.c(projectMap, "my_ws_name"));
        binding.tvProjectId.setText(MapUtils.c(projectMap, "sc_id"));

        binding.projectSettings.setOnClickListener(v -> {
            toProjectSettingOrRequestPermission(projectMap, position);
            projectOptionsBSD.dismiss();
        });

        binding.projectBackup.setOnClickListener(v -> {
            backupProject(projectMap);
            projectOptionsBSD.dismiss();
        });

        binding.pinProject.setOnClickListener(v -> {
            changePinState(projectMap);
            projectOptionsBSD.dismiss();
        });

        binding.exportSign.setOnClickListener(v -> {
            toExportProjectActivity(projectMap);
            projectOptionsBSD.dismiss();
        });

        binding.projectConfig.setOnClickListener(v -> {
            showProjectSettingDialog(projectMap);
            projectOptionsBSD.dismiss();
        });

        binding.projectDelete.setOnClickListener(v -> {
            projectOptionsBSD.dismiss();
            MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(activity);
            dialog.setIcon(R.drawable.icon_delete);
            dialog.setTitle(R.string.delete_project_dialog_title);
            dialog.setMessage(Helper.getResString(R.string.delete_project_dialog_message).replace("%1$s", MapUtils.c(projectMap, "my_app_name")));
            dialog.setPositiveButton(R.string.common_word_delete, (v1, which) -> {
                deleteProject(projectMap, position);
                v1.dismiss();
            });
            dialog.setNegativeButton(R.string.common_word_cancel, null);
            dialog.show();
        });

        if (isPinned(projectMap)) {
            binding.pinIcon.setImageResource(R.drawable.ic_mtrl_unpin);
            binding.pinText.setText(R.string.common_word_unpin_project);
        } else {
            binding.pinIcon.setImageResource(R.drawable.ic_mtrl_pin);
            binding.pinText.setText(R.string.common_word_pin_project);
        }

        projectOptionsBSD.show();
    }

    public static class ProjectViewHolder extends RecyclerView.ViewHolder {
        final MyprojectsItemBinding binding;

        ProjectViewHolder(MyprojectsItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
