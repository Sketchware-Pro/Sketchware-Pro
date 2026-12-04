package com.besome.sketch.editor.property;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.besome.sketch.beans.ProjectFileBean;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;

import a.a.a.Kw;
import a.a.a.UiUtils;
import a.a.a.wB;
import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.databinding.PropertyPopupSelectorSingleBinding;
import pro.sketchware.databinding.PropertySelectorItemBinding;

@SuppressLint("ViewConstructor")
public class PropertyCustomViewItem extends RelativeLayout implements View.OnClickListener {

    public PropertySelectorItemBinding binding;
    private String key = "";
    private String value = "";
    private TextView tvName;
    private TextView tvValue;
    private ImageView imgLeftIcon;
    private int f;
    private View propertyItem;
    private View propertyMenuItem;
    private Kw propertyValueChangeListener;
    private ArrayList<ProjectFileBean> customViews;

    public PropertyCustomViewItem(Context context, boolean idk) {
        super(context);
        a(idk);
    }

    private RadioButton a(String fileName) {
        RadioButton radioButton = new RadioButton(getContext());
        radioButton.setText(fileName);
        radioButton.setTag(fileName);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, (int) (wB.a(getContext(), 1.0F) * 40.0F));
        radioButton.setGravity(19);
        radioButton.setLayoutParams(layoutParams);
        return radioButton;
    }

    private void a() {
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(getContext());
        dialog.setTitle(Helper.getText(tvName));
        dialog.setIcon(f);
        PropertyPopupSelectorSingleBinding propertyBinding = PropertyPopupSelectorSingleBinding.inflate(((Activity) getContext()).getLayoutInflater());
        RadioGroup rgContent = propertyBinding.rgContent;
        rgContent.addView(a("none"));

        for (ProjectFileBean projectFileBean : customViews) {
            RadioButton var4 = a(projectFileBean.fileName);
            propertyBinding.rgContent.addView(var4);
        }

        ((RadioButton) rgContent.getChildAt(0)).setChecked(true);

        for (int i = 0, childCount = rgContent.getChildCount(); i < childCount; i++) {
            RadioButton radioButton = (RadioButton) rgContent.getChildAt(i);
            if (radioButton.getTag().toString().equals(value)) {
                radioButton.setChecked(true);
            }
        }

        dialog.setView(propertyBinding.getRoot());
        dialog.setPositiveButton(R.string.common_word_select, (v, which) -> {
            for (int i = 0, childCount = rgContent.getChildCount(); i < childCount; i++) {
                RadioButton radioButton = (RadioButton) rgContent.getChildAt(i);

                if (radioButton.isChecked()) {
                    setValue(radioButton.getTag().toString());
                }
            }
            if (propertyValueChangeListener != null) {
                propertyValueChangeListener.a(key, value);
            }
            v.dismiss();
        });
        dialog.setNegativeButton(R.string.common_word_cancel, null);
        dialog.show();
    }

    private void a(boolean var2) {
        binding = PropertySelectorItemBinding.inflate(LayoutInflater.from(getContext()), this, true);
        tvName = binding.tvName;
        tvValue = binding.tvValue;
        propertyItem = binding.propertyItem;
        propertyMenuItem = binding.propertyMenuItem.getRoot();
        imgLeftIcon = binding.imgLeftIcon;
//        if (var2) {
//            propertyMenuItem.setOnClickListener(this);
//            propertyMenuItem.setSoundEffectsEnabled(true);
//        }
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
        int var2 = getResources().getIdentifier(key, "string", getContext().getPackageName());
        if (var2 > 0) {
            tvName.setText(var2);
            f = R.drawable.ic_mtrl_interface;
            if (propertyMenuItem.getVisibility() == View.VISIBLE) {
                binding.propertyMenuItem.imgIcon.setImageResource(f);
                binding.propertyMenuItem.tvTitle.setText(var2);
            } else {
                imgLeftIcon.setImageResource(f);
            }
        }

    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        if (TextUtils.isEmpty(value)) {
            value = "none";
        }
        this.value = value;
        tvValue.setText(value);
    }

    @Override
    public void onClick(View var1) {
        if (!UiUtils.a()) {
            if ("property_custom_view_listview".equals(key)) {
                a();
            }
        }
    }

    public void setCustomView(ArrayList<ProjectFileBean> customView) {
        customViews = customView;
    }

    public void setOnPropertyValueChangeListener(Kw var1) {
        propertyValueChangeListener = var1;
    }

    public void setOrientationItem(int orientationItem) {
        if (orientationItem == 0) {
            propertyItem.setVisibility(GONE);
            propertyMenuItem.setVisibility(VISIBLE);
            propertyItem.setOnClickListener(null);
            propertyMenuItem.setOnClickListener(this);
        } else {
            propertyItem.setVisibility(VISIBLE);
            propertyMenuItem.setVisibility(GONE);
            propertyItem.setOnClickListener(this);
            propertyMenuItem.setOnClickListener(null);
        }
    }
}
