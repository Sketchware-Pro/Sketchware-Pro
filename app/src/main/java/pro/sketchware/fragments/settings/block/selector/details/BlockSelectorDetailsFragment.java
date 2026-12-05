package pro.sketchware.fragments.settings.block.selector.details;

import pro.sketchware.R;

import static pro.sketchware.utility.GsonUtils.getGson;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;

import java.util.List;

import a.a.a.qA;
import mod.hey.studios.util.Helper;
import pro.sketchware.databinding.DialogAddCustomActivityBinding;
import pro.sketchware.databinding.DialogSelectorActionsBinding;
import pro.sketchware.databinding.FragmentBlockSelectorManagerBinding;
import pro.sketchware.fragments.settings.block.selector.BlockSelectorConsts;
import pro.sketchware.fragments.settings.block.selector.Selector;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.SketchwareUtil;

public class BlockSelectorDetailsFragment extends qA {
    private int index;
    private List<Selector> selectors;
    private FragmentBlockSelectorManagerBinding binding;
    private BlockSelectorDetailsAdapter adapter;

    public static BlockSelectorDetailsFragment newInstance(int index, ArrayList<Selector> selectors) {
        var fragment = new BlockSelectorDetailsFragment();
        var args = new Bundle();
        args.putInt("index", index);
        args.putParcelableArrayList("selectors", selectors);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Bundle args = getArguments();
        index = args.getInt("index");
        selectors = args.getParcelableArrayList("selectors");
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentBlockSelectorManagerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        configureToolbar(binding.toolbar);

        adapter = new BlockSelectorDetailsAdapter(
                (selector, indexA) -> showActionsDialog(indexA)
        );

        adapter.submitList(new ArrayList<>(selectors.get(index).getData()));
        binding.list.setAdapter(adapter);

        binding.createNew.setOnClickListener(v -> showCreateEditDialog(false, 0));

        {
            View view1 = binding.appBarLayout;
            int left = view1.getPaddingLeft();
            int top = view1.getPaddingTop();
            int right = view1.getPaddingRight();
            int bottom = view1.getPaddingBottom();

            ViewCompat.setOnApplyWindowInsetsListener(view1, (v, i) -> {
                Insets insets = i.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                v.setPadding(left + insets.left, top + insets.top, right + insets.right, bottom + insets.bottom);
                return i;
            });
        }

        {
            View view1 = binding.content;
            int left = view1.getPaddingLeft();
            int top = view1.getPaddingTop();
            int right = view1.getPaddingRight();
            int bottom = view1.getPaddingBottom();

            ViewCompat.setOnApplyWindowInsetsListener(view1, (v, i) -> {
                Insets insets = i.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                v.setPadding(left + insets.left, top, right + insets.right, bottom + insets.bottom);
                return i;
            });
        }

        {
            View view1 = binding.createNew;
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) view1.getLayoutParams();
            int end = lp.getMarginEnd();
            int bottom = lp.bottomMargin;

            ViewCompat.setOnApplyWindowInsetsListener(view1, (v, i) -> {
                Insets insets = i.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                lp.setMarginEnd(end + insets.right);
                lp.bottomMargin = bottom + insets.bottom;
                v.setLayoutParams(lp);
                return i;
            });
        }
    }

    private void showCreateEditDialog(boolean isEdit, int indexA) {
        DialogAddCustomActivityBinding dialogBinding = DialogAddCustomActivityBinding.inflate(LayoutInflater.from(requireContext()));
        dialogBinding.activityNameInputLayout.setHint(R.string.common_word_name);
        if (isEdit) {
            dialogBinding.activityNameInput.setText(selectors.get(index).getData().get(indexA));
        }

        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(requireActivity());
        dialog.setTitle(isEdit ? R.string.block_selector_edit_selector : R.string.title_new_selector_item);
        dialog.setPositiveButton(isEdit ? R.string.common_word_save : R.string.common_word_create, (v, which) -> {
            String newItem = Helper.getText(dialogBinding.activityNameInput);
            if (newItem != null && !newItem.isEmpty()) {
                if (!isEdit) {
                    if (selectors.get(index).getData().contains(newItem)) {
                        SketchwareUtil.toastError(Helper.getResString(R.string.block_selector_item_name_exists));
                        return;
                    }
                    selectors.get(index).getData().add(newItem);
                } else {
                    selectors.get(index).getData().set(indexA, newItem);
                }
                saveAll();
                adapter.submitList(new ArrayList<>(selectors.get(index).getData()));
            }
            v.dismiss();
        });
        dialog.setNegativeButton(R.string.common_word_cancel, null);
        dialog.setView(dialogBinding.getRoot());
        dialog.show();
    }

    private void showActionsDialog(int indexA) {
        DialogSelectorActionsBinding dialogBinding = DialogSelectorActionsBinding.inflate(LayoutInflater.from(requireContext()));

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireActivity()).create();
        dialog.setTitle(R.string.common_word_actions);
        dialog.setView(dialogBinding.getRoot());

        dialogBinding.edit.setOnClickListener(v -> {
            dialog.dismiss();
            showCreateEditDialog(true, indexA);
        });

        dialogBinding.export.setVisibility(View.GONE);

        dialogBinding.delete.setOnClickListener(v -> {
            dialog.dismiss();
            showConfirmationDialog(
                    Helper.getResString(R.string.block_selector_confirm_delete_selector_item),
                    confirmDialog -> {
                        selectors.get(index).getData().remove(indexA);
                        saveAll();
                        adapter.submitList(new ArrayList<>(selectors.get(index).getData()));
                        confirmDialog.dismiss();
                    },
                    DialogInterface::dismiss
            );
        });

        dialog.show();
    }

    private void showConfirmationDialog(String message, OnDialogClickListener onConfirm, OnDialogClickListener onCancel) {
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(requireActivity());
        dialog.setTitle(R.string.common_word_attention);
        dialog.setMessage(message);
        dialog.setPositiveButton(R.string.common_word_yes, (v, which) -> onConfirm.onClick(v));
        dialog.setNegativeButton(R.string.common_word_cancel, (v, which) -> onCancel.onClick(v));

        dialog.show();
    }

    private void saveAll() {
        FileUtil.writeFile(BlockSelectorConsts.BLOCK_SELECTORS_FILE.getAbsolutePath(), getGson().toJson(selectors));
        SketchwareUtil.toast(Helper.getResString(R.string.block_selector_saved_excl));
    }

    @Override
    public void configureToolbar(@NonNull MaterialToolbar toolbar) {
        super.configureToolbar(toolbar);
        if (!selectors.get(index).getName().isEmpty()) {
            toolbar.setTitle(selectors.get(index).getName());
        }
        toolbar.getMenu().clear();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @FunctionalInterface
    public interface OnDialogClickListener {
        void onClick(DialogInterface dialog);
    }
}