package mod.hey.studios.project.custom_blocks;

import android.app.Activity;
import androidx.appcompat.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.besome.sketch.beans.BlockBean;
import com.besome.sketch.lib.ui.ColorPickerDialog;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import a.a.a.Rs;
import mod.hey.studios.editor.manage.block.ExtraBlockInfo;
import mod.hey.studios.editor.manage.block.v2.BlockLoader;
import mod.hey.studios.util.Helper;
import mod.hilal.saif.activities.tools.ConfigActivity;
import pro.sketchware.R;
import pro.sketchware.databinding.DialogPaletteBinding;
import pro.sketchware.databinding.ItemCustomBlockBinding;
import pro.sketchware.databinding.ViewUsedCustomBlocksBinding;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.SketchwareUtil;

public class CustomBlocksDialog {

    private ViewUsedCustomBlocksBinding dialogBinding;
    private AlertDialog dialog;
    private String sc_id;

    private CustomBlocksManager customBlocksManager;
    private ArrayList<BlockBean> customBlocks;
    private BlocksAdapter blocksAdapter;
    private final Set<String> importableOpCodes = new HashSet<>();
    private final Set<String> missingOpCodes = new HashSet<>();

    public void show(Activity context, String sc_id) {
        this.sc_id = sc_id;

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            if (context.isFinishing() || context.isDestroyed()) return;
            customBlocksManager = new CustomBlocksManager(context, sc_id);
            customBlocks = customBlocksManager.getUsedBlocks();
            if (context.isFinishing() || context.isDestroyed()) return;

            importableOpCodes.clear();
            missingOpCodes.clear();
            for (BlockBean block : customBlocks) {
                ExtraBlockInfo globalInfo = BlockLoader.getBlockInfo(block.opCode);
                if (globalInfo.isMissing) {
                    boolean inProject = (customBlocksManager != null && customBlocksManager.contains(block.opCode))
                            || !BlockLoader.getBlockFromProject(sc_id, block.opCode).isMissing;
                    if (inProject) {
                        importableOpCodes.add(block.opCode);
                    } else {
                        missingOpCodes.add(block.opCode);
                    }
                }
            }

            int missingBlocks = (int) customBlocks.stream().filter(this::isMissingBlock).count();

            HashMap<Integer, Rs> preloadedBlocks = new HashMap<>();
            if (!customBlocks.isEmpty()) {
                for (int i = 0; i < customBlocks.size(); i++) {
                    BlockBean block = customBlocks.get(i);
                    preloadedBlocks.put(i, createBlock(context, block));
                }
            }

            context.runOnUiThread(() -> {
                if (context.isFinishing() || context.isDestroyed()) return;

                dialogBinding = ViewUsedCustomBlocksBinding.inflate(context.getLayoutInflater());
                dialog = new MaterialAlertDialogBuilder(context)
                        .setTitle(R.string.used_custom_blocks)
                        .setPositiveButton(R.string.common_word_import, null)
                        .setNegativeButton(R.string.common_word_dismiss, (dialogInterface, which) -> dialogInterface.dismiss())
                        .setView(dialogBinding.getRoot())
                        .show();

                if (missingBlocks > 0) {
                    String errorMsg = (missingBlocks == 1)
                            ? Helper.getResString(R.string.custom_blocks_one_missing_block)
                            : Helper.getResString(R.string.custom_blocks_missing_blocks_count, missingBlocks);
                    SketchwareUtil.toastError(errorMsg);
                }

                if (!customBlocks.isEmpty()) {
                    dialogBinding.selectionRow.setVisibility(View.VISIBLE);
                    blocksAdapter = new BlocksAdapter(customBlocks, preloadedBlocks, this::updateSelectionButtons);
                    dialogBinding.recyclerView.setAdapter(blocksAdapter);
                    updateSelectionButtons();
                    dialogBinding.selectAll.setOnClickListener(v -> {
                        blocksAdapter.selectAll();
                        updateSelectionButtons();
                    });
                    dialogBinding.clearSelection.setOnClickListener(v -> {
                        blocksAdapter.clear();
                        updateSelectionButtons();
                    });

                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                        ArrayList<BlockBean> selectedBeans = new ArrayList<>();
                        for (BlockBean bean : customBlocks) {
                            if (bean.isSelected && canImport(bean)) selectedBeans.add(bean);
                        }
                        if (selectedBeans.isEmpty()) {
                            SketchwareUtil.toastError(Helper.getResString(R.string.custom_blocks_select_at_least_one_block));
                            return;
                        }
                        importAll(context, customBlocksManager, selectedBeans);
                        dialog.dismiss();
                    });
                } else {
                    View titleView = dialog.findViewById(R.id.alertTitle);
                    if (titleView != null) titleView.setVisibility(View.GONE);
                    dialogBinding.emptyState.setVisibility(View.VISIBLE);
                    dialogBinding.subtitle.setText(R.string.custom_blocks_no_custom_blocks_used);
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setVisibility(View.GONE);
                }
            });
        });
        executor.shutdown();
    }

    private void updateSelectionButtons() {
        if (dialogBinding == null) return;
        int selectedCount = 0;
        for (BlockBean bean : customBlocks) {
            if (bean.isSelected && canImport(bean)) selectedCount++;
        }
        dialogBinding.selectionCount.setText(
                Helper.getResString(R.string.code_shrinking_full_mode_selected_count, selectedCount));
        dialogBinding.clearSelection.setEnabled(selectedCount > 0);
        if (dialog != null) {
            var positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (positiveButton != null) {
                positiveButton.setEnabled(selectedCount > 0);
            }
        }
    }

    private boolean canImport(BlockBean block) {
        return importableOpCodes.contains(block.opCode);
    }

    private void importAll(Context context, CustomBlocksManager customBlocksManager, ArrayList<BlockBean> list) {
        ArrayList<HashMap<String, Object>> blocksList = new ArrayList<>();
        String paletteDir = getConfigPath(ConfigActivity.SETTING_BLOCKMANAGER_DIRECTORY_PALETTE_FILE_PATH);
        String blocksDir = getConfigPath(ConfigActivity.SETTING_BLOCKMANAGER_DIRECTORY_BLOCK_FILE_PATH);

        ArrayList<HashMap<String, Object>> allBlocksList = loadJsonList(blocksDir);
        ArrayList<HashMap<String, Object>> paletteList = loadJsonList(paletteDir);

        if (paletteList.isEmpty()) {
            showCreatePaletteDialog(context, paletteList, paletteDir, customBlocksManager, list, blocksList, allBlocksList, blocksDir);
            return;
        }

        ArrayList<String> paletteNames = new ArrayList<>();
        for (HashMap<String, Object> map : paletteList) {
            if (map.get("name") instanceof String) {
                paletteNames.add((String) map.get("name"));
            }
        }

        AtomicInteger selectedPalette = new AtomicInteger(paletteList.size() - 1);

        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.custom_blocks_import_custom_blocks_to)
                .setSingleChoiceItems(paletteNames.toArray(new String[0]), selectedPalette.get(), (dialog, which) -> selectedPalette.set(which))
                .setNegativeButton(R.string.custom_blocks_create_new_palette, (dialog, which) -> {
                    showCreatePaletteDialog(context, paletteList, paletteDir, customBlocksManager, list, blocksList, allBlocksList, blocksDir);
                    dialog.dismiss();
                })
                .setPositiveButton(R.string.common_word_import, (dialog, which) -> {
                    addBlocksToList(customBlocksManager, list, blocksList, selectedPalette.get() + 9);
                    allBlocksList.addAll(blocksList);
                    FileUtil.writeFile(blocksDir, new Gson().toJson(allBlocksList));
                    BlockLoader.refresh();
                    SketchwareUtil.toast(Helper.getResString(R.string.custom_blocks_blocks_imported));
                })
                .show();
    }

    private String getConfigPath(String settingKey) {
        return FileUtil.getExternalStorageDir() + ConfigActivity.getStringSettingValueOrSetAndGet(
                settingKey, (String) ConfigActivity.getDefaultValue(settingKey));
    }

    private ArrayList<HashMap<String, Object>> loadJsonList(String path) {
        ArrayList<HashMap<String, Object>> result = new ArrayList<>();
        if (FileUtil.isExistFile(path)) {
            try {
                String content = FileUtil.readFile(path);
                if (!content.isEmpty()) {
                    result = new Gson().fromJson(content, Helper.TYPE_MAP_LIST);
                }
            } catch (JsonParseException | NullPointerException ignored) {
            }
        }
        return result;
    }

    private void showCreatePaletteDialog(Context context,
                                         ArrayList<HashMap<String, Object>> paletteList,
                                         String paletteDir,
                                         CustomBlocksManager customBlocksManager,
                                         ArrayList<BlockBean> list,
                                         ArrayList<HashMap<String, Object>> blocksList,
                                         ArrayList<HashMap<String, Object>> allBlocksList,
                                         String blocksDir) {

        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(context);
        dialog.setIcon(R.drawable.icon_style_white_96);
        dialog.setTitle(R.string.title_create_a_new_palette);

        DialogPaletteBinding binding = DialogPaletteBinding.inflate(((Activity) context).getLayoutInflater());

        binding.openColorPalette.setOnClickListener(v -> {
            ColorPickerDialog colorPicker = new ColorPickerDialog((Activity) context, 0, true, false);
            colorPicker.a(new ColorPickerDialog.b() {
                @Override
                public void a(int colorInt) {
                    binding.colorEditText.setText(getHexColor(colorInt));
                }

                @Override
                public void a(String var1, int var2) {
                }
            });
            colorPicker.showAtLocation(binding.openColorPalette, Gravity.CENTER, 0, 0);
        });

        dialog.setView(binding.getRoot());
        dialog.setPositiveButton(R.string.common_word_save, (dialogInterface, which) -> {
            String name = Helper.getText(binding.nameEditText);
            String color = Helper.getText(binding.colorEditText);

            if (!validateInput(binding, name, color)) return;

            HashMap<String, Object> newPalette = new HashMap<>();
            newPalette.put("name", name);
            newPalette.put("color", color);
            paletteList.add(newPalette);
            FileUtil.writeFile(paletteDir, new Gson().toJson(paletteList));

            addBlocksToList(customBlocksManager, list, blocksList, paletteList.size() + 8);
            allBlocksList.addAll(blocksList);
            FileUtil.writeFile(blocksDir, new Gson().toJson(allBlocksList));
            BlockLoader.refresh();
            SketchwareUtil.toast(Helper.getResString(R.string.custom_blocks_blocks_imported));
            dialogInterface.dismiss();
        });
        dialog.setNegativeButton(R.string.common_word_cancel, null);
        dialog.show();
    }

    private boolean isMissingBlock(@NonNull BlockBean block) {
        return missingOpCodes.contains(block.opCode);
    }

    private boolean validateInput(DialogPaletteBinding binding, String name, String color) {
        if (name.isEmpty()) {
            binding.name.setError(Helper.getResString(R.string.custom_blocks_name_cannot_be_empty));
            binding.name.requestFocus();
            return false;
        }
        if (color.isEmpty()) {
            binding.color.setError(Helper.getResString(R.string.custom_blocks_color_cannot_be_empty));
            binding.color.requestFocus();
            return false;
        }
        try {
            Color.parseColor(color);
        } catch (IllegalArgumentException e) {
            binding.color.setError(Helper.getResString(R.string.custom_blocks_invalid_hex_color));
            binding.color.requestFocus();
            return false;
        }
        return true;
    }

    private void addBlocksToList(CustomBlocksManager customBlocksManager,
                                 ArrayList<BlockBean> list,
                                 ArrayList<HashMap<String, Object>> blocksList,
                                 int paletteIndex) {
        for (BlockBean block : list) {
            try {
                HashMap<String, Object> blockData = new HashMap<>();
                blockData.put("name", block.opCode);
                blockData.put("type", block.type);
                blockData.put("typeName", block.typeName);
                blockData.put("spec", block.spec);
                blockData.put("color", getHexColor(block.color));
                blockData.put("spec2", customBlocksManager.getCustomBlockSpec2(block.opCode));
                blockData.put("code", customBlocksManager.getCustomBlockCode(block.opCode));
                blockData.put("palette", String.valueOf(paletteIndex));
                blocksList.add(blockData);
            } catch (Exception ignored) {
            }
        }
    }

    private String getHexColor(int color) {
        return String.format("#%06X", (0xFFFFFF & color));
    }

    private Rs createBlock(Context context, BlockBean blockBean) {
        Rs block = new Rs(
                context,
                Integer.parseInt(blockBean.id),
                blockBean.spec,
                blockBean.type,
                blockBean.typeName,
                blockBean.opCode
        );
        block.e = blockBean.color;
        return block;
    }

    public class BlocksAdapter extends RecyclerView.Adapter<BlocksAdapter.ViewHolder> {

        private final ArrayList<BlockBean> blockBeans;
        private final HashMap<Integer, Rs> preloadedBlocks;
        private final Runnable onSelectionChanged;

        public BlocksAdapter(ArrayList<BlockBean> blockBeans,
                             HashMap<Integer, Rs> preloadedBlocks,
                             Runnable onSelectionChanged) {
            this.blockBeans = blockBeans;
            this.preloadedBlocks = preloadedBlocks;
            this.onSelectionChanged = onSelectionChanged;
        }

        public void selectAll() {
            for (BlockBean block : blockBeans) {
                if (canImport(block)) block.isSelected = true;
            }
            notifyDataSetChanged();
        }

        public void clear() {
            for (BlockBean block : blockBeans) {
                block.isSelected = false;
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemCustomBlockBinding binding = ItemCustomBlockBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false
            );
            return new ViewHolder(binding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.bind(blockBeans.get(position), position);
        }

        @Override
        public int getItemCount() {
            return blockBeans.size();
        }

        public class ViewHolder extends RecyclerView.ViewHolder {

            private final ItemCustomBlockBinding binding;

            public ViewHolder(@NonNull ItemCustomBlockBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }

            public void bind(@NonNull BlockBean block, int position) {
                String blockInfo = getBlockInfo(block);
                binding.tvBlockId.setText(blockInfo);
                addCustomBlockView(binding.customBlocksContainer, itemView.getContext(), block, position);
                setupCheckBox(block);
                setupClickListener(block);

                boolean isImportable = canImport(block);
                itemView.setAlpha(isImportable ? 1.0f : 0.6f);
                if (isMissingBlock(block)) {
                    binding.tvBlockId.setTextColor(MaterialColors.getColor(binding.tvBlockId, R.attr.colorError));
                } else {
                    binding.tvBlockId.setTextColor(MaterialColors.getColor(binding.tvBlockId, R.attr.colorOnSurface));
                }
            }

            private void addCustomBlockView(ViewGroup container, Context context, BlockBean block, int position) {
                container.removeAllViews();

                View view = preloadedBlocks.get(position);
                if (view != null) {
                    ViewParent parent = view.getParent();
                    if (parent instanceof ViewGroup) {
                        ((ViewGroup) parent).removeView(view);
                    }
                    container.addView(view);
                } else {
                    container.addView(createBlock(context, block));
                }
            }

            private void setupCheckBox(@NonNull BlockBean block) {
                boolean isImportable = canImport(block);
                binding.checkBox.setEnabled(isImportable);

                if (isImportable) {
                    binding.checkBox.setChecked(block.isSelected);
                } else {
                    binding.checkBox.setChecked(false);
                }

                binding.checkBox.setOnClickListener(v -> {
                    if (isImportable) {
                        block.isSelected = binding.checkBox.isChecked();
                        onSelectionChanged.run();
                    } else {
                        binding.checkBox.setChecked(false);
                        handleNonImportableClick(block);
                    }
                });
            }

            private void setupClickListener(@NonNull BlockBean block) {
                boolean isImportable = canImport(block);
                View.OnClickListener toggleListener = view -> {
                    if (isImportable) {
                        boolean reversedState = !binding.checkBox.isChecked();
                        binding.checkBox.setChecked(reversedState);
                        block.isSelected = reversedState;
                        onSelectionChanged.run();
                    } else {
                        handleNonImportableClick(block);
                    }
                };
                binding.transparentOverlay.setOnClickListener(toggleListener);
                itemView.setOnClickListener(toggleListener);
            }

            private void handleNonImportableClick(@NonNull BlockBean block) {
                if (isMissingBlock(block)) {
                    SketchwareUtil.toastError(Helper.getResString(R.string.custom_blocks_block_is_missing));
                } else {
                    SketchwareUtil.toastError(Helper.getResString(R.string.custom_blocks_block_already_in_collection));
                }
            }

            private String getBlockInfo(@NonNull BlockBean block) {
                if (isMissingBlock(block)) {
                    return "Missing";
                }
                return block.opCode;
            }
        }
    }

}