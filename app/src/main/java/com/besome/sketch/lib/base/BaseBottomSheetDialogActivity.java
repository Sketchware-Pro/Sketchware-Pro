package com.besome.sketch.lib.base;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.coordinatorlayout.widget.CoordinatorLayout;

import com.google.android.material.bottomsheet.BottomSheetBehavior;

import a.a.a.UiUtils;
import a.a.a.wB;
import pro.sketchware.R;
import pro.sketchware.databinding.CommonBottomSheetDialogLayoutBinding;

public class BaseBottomSheetDialogActivity extends BaseAppCompatActivity {

    public BottomSheetBehavior<View> bottomSheetBehavior;
    public CoordinatorLayout dialogContainerView;
    public ViewGroup dialogContentView;
    public ConstraintLayout dialogButtonsView;
    public LinearLayout dialogTitleView;
    public TextView dialogTitle;
    public ImageView dialogIcon;
    public TextView dialogDefaultButton;
    public TextView r; // dialogPositiveButton
    public TextView s; // dialogNegativeButton

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CommonBottomSheetDialogLayoutBinding binding = CommonBottomSheetDialogLayoutBinding.inflate(getLayoutInflater());
        super.setContentView(binding.getRoot());
        pro.sketchware.utility.UI.addSystemWindowInsetToPadding(binding.getRoot(), true, true, true, true);

        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#66000000"));
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        overridePendingTransition(R.anim.design_bottom_sheet_slide_in, 0);

        dialogIcon = binding.commonDialogIcon;
        dialogContainerView = binding.commonDialogContainer;
        View bottomSheet = binding.bottomSheet;
        bottomSheetBehavior = BottomSheetBehavior.from(bottomSheet);
        dialogContentView = binding.commonDialogContent;
        dialogButtonsView = binding.commonDialogButtonLayout;
        dialogTitle = binding.commonDialogTvTitle;
        dialogTitleView = binding.commonDialogTitleLayout;
        dialogDefaultButton = binding.commonDialogDefaultButton;
        r = binding.commonDialogOkButton;
        s = binding.commonDialogCancelButton;

        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        bottomSheetBehavior.setHideable(true);

        bottomSheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View view, int newState) {
                if (newState == BottomSheetBehavior.STATE_HIDDEN) {
                    BaseBottomSheetDialogActivity.super.finish();
                    overridePendingTransition(0, R.anim.design_bottom_sheet_slide_out);
                }
            }

            @Override
            public void onSlide(@NonNull View view, float v) {
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
            }
        });

        dialogContainerView.setOnClickListener(v -> {
            if (!UiUtils.a()) {
                finish();
            }
        });
        dialogIcon.setVisibility(View.GONE);
    }

    @Override
    public void setContentView(int layoutResID) {
        wB.a(this, dialogContentView, layoutResID);
    }

    public void a(boolean var1) {
        if (var1) {
            dialogContainerView.setOnClickListener(v -> {
                if (!UiUtils.a()) {
                    finish();
                }
            });
            return;
        }
        dialogContainerView.setOnClickListener(null);
    }

    public void b(String cancelText) {
        s.setText(cancelText);
    }

    public void c(String defaultText) {
        dialogDefaultButton.setText(defaultText);
    }

    public void d(String okText) {
        r.setText(okText);
    }

    public void e(String title) {
        dialogTitle.setText(title);
    }

    public void f(int iconResId) {
        dialogIcon.setImageResource(iconResId);
        dialogIcon.setVisibility(View.VISIBLE);
    }

    public void l() {
        dialogButtonsView.setVisibility(View.GONE);
    }

    public void m() {
        dialogTitleView.setVisibility(View.GONE);
    }

    @Override
    public void finish() {
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);
    }

    @Override
    public void setContentView(View view) {
        dialogContentView.addView(view);
    }
}
