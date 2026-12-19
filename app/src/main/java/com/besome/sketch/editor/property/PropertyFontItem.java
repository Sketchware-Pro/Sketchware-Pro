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
public class PropertyFontItem extends RelativeLayout implements View.OnClickListener {

    public static final String NONE_VALUE = "";

    public PropertySelectorItemBinding binding;
    private String key = "";
    private String value = NONE_VALUE;
    private TextView tvName;
    private TextView tvValue;
    private ImageView imgLeftIcon;
    private int f;
    private View propertyItem;
    private View propertyMenuItem;
    private Kw propertyValueChangeListener;
    private ArrayList<String> fonts = new ArrayList<>();

    public PropertyFontItem(Context context, boolean idk) {
        super(context);
        a(idk);
    }

    private RadioButton a(String fontName) {
        return a(fontName, fontName);
    }

    private RadioButton a(String text, String tag) {
        RadioButton radioButton = new RadioButton(getContext());
        radioButton.setText(text);
        radioButton.setTag(tag);
        LinearLayout.LayoutParams layoutParams =
                new LinearLayout.LayoutParams(-1, (int) (wB.a(getContext(), 1.0F) * 40.0F));
        radioButton.setGravity(19);
        radioButton.setLayoutParams(layoutParams);
        return radioButton;
    }

    private void a() {
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(getContext());
        dialog.setTitle(Helper.getText(tvName));
        dialog.setIcon(f);
        PropertyPopupSelectorSingleBinding propertyBinding =
                PropertyPopupSelectorSingleBinding.inflate(((Activity) getContext()).getLayoutInflater());
        RadioGroup rgContent = propertyBinding.rgContent;
        rgContent.addView(a("none", NONE_VALUE));

        for (String fontName : fonts) {
            rgContent.addView(a(fontName));
        }

        ((RadioButton) rgContent.getChildAt(0)).setChecked(true);
        for (int i = 0, childCount = rgContent.getChildCount(); i < childCount; i++) {
            RadioButton radioButton = (RadioButton) rgContent.getChildAt(i);
            if (value != null && radioButton.getTag().toString().equals(value)) {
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
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
        int identifier = getResources().getIdentifier(key, "string", getContext().getPackageName());
        if (identifier > 0) {
            tvName.setText(identifier);
            f = R.drawable.ic_mtrl_font;
            if (propertyMenuItem.getVisibility() == View.VISIBLE) {
                binding.propertyMenuItem.imgIcon.setImageResource(f);
                binding.propertyMenuItem.tvTitle.setText(identifier);
            } else {
                imgLeftIcon.setImageResource(f);
            }
        }
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = TextUtils.isEmpty(value) ? NONE_VALUE : value;
        tvValue.setText(this.value.isEmpty() ? "none" : this.value);
    }

    public void setFonts(ArrayList<String> fonts) {
        this.fonts = fonts == null ? new ArrayList<>() : fonts;
    }

    @Override
    public void onClick(View var1) {
        if (!UiUtils.a()) {
            if ("property_font".equals(key)) {
                a();
            }
        }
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
