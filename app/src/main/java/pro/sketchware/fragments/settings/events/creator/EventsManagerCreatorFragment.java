package pro.sketchware.fragments.settings.events.creator;

import static pro.sketchware.utility.GsonUtils.getGson;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.HashMap;

import a.a.a.oq;
import a.a.a.qA;
import mod.hey.studios.util.Helper;
import mod.hilal.saif.activities.tools.IconSelectorDialog;
import mod.hilal.saif.events.EventsHandler;
import mod.jbk.util.OldResourceIdMapper;
import pro.sketchware.R;
import pro.sketchware.databinding.FragmentEventsManagerCreatorBinding;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.SketchwareUtil;

public class EventsManagerCreatorFragment extends qA {

    private String _code;
    private String _desc;
    private String _icon;
    private String _name;
    private String _par;
    private String _spec;
    private String _var;
    private String event_name = "";
    private boolean isActivityEvent;
    private boolean isEdit;
    private String lisName;

    private FragmentEventsManagerCreatorBinding binding;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null && getArguments().containsKey("lis_name")) {
            lisName = getArguments().getString("lis_name");
            isActivityEvent = lisName.isEmpty();
        }
        if (getArguments() != null && getArguments().containsKey("event")) {
            event_name = getArguments().getString("event");
            isEdit = true;
            _name = getArguments().getString("_name");
            _var = getArguments().getString("_var");
            _icon = getArguments().getString("_icon");
            _desc = getArguments().getString("_desc");
            _par = getArguments().getString("_par");
            _spec = getArguments().getString("_spec");
            _code = getArguments().getString("_code");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentEventsManagerCreatorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setToolbar();
        getViewsById();
        setupViews();

        if (isEdit) fillUp();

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
                Insets insets = i.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime() | WindowInsetsCompat.Type.displayCutout());
                v.setPadding(left + insets.left, top, right + insets.right, bottom + insets.bottom);
                return i;
            });
        }
    }

    private void fillUp() {
        binding.eventsCreatorEventname.setText(_name);
        binding.eventsCreatorVarname.setText(_var);
        binding.eventsCreatorIcon.setText(_icon);
        binding.eventsCreatorDesc.setText(_desc);
        binding.eventsCreatorParams.setText(_par);
        binding.eventsCreatorSpec.setText(_spec);
        binding.eventsCreatorCode.setText(_code);
    }

    private boolean filledIn() {
        if (isActivityEvent) {
            return !Helper.getText(binding.eventsCreatorEventname).isEmpty()
                    && !Helper.getText(binding.eventsCreatorSpec).isEmpty()
                    && !Helper.getText(binding.eventsCreatorCode).isEmpty();
        } else {
            return !Helper.getText(binding.eventsCreatorEventname).isEmpty()
                    && !Helper.getText(binding.eventsCreatorVarname).isEmpty()
                    && !Helper.getText(binding.eventsCreatorIcon).isEmpty()
                    && !Helper.getText(binding.eventsCreatorSpec).isEmpty()
                    && !Helper.getText(binding.eventsCreatorCode).isEmpty();
        }
    }

    private void getViewsById() {
        ((View) binding.eventsCreatorListenercode.getParent().getParent()).setVisibility(View.GONE);
        binding.eventsCreatorChooseicon.setImageResource(R.drawable.ic_mtrl_add);
        if (isActivityEvent) {
            binding.eventsCreatorVarname.setText("");
            ((View) binding.eventsCreatorVarname.getParent().getParent()).setVisibility(View.GONE);
            binding.eventsCreatorIcon.setText("2131165298");
            ((View) binding.eventsCreatorIcon.getParent().getParent().getParent()).setVisibility(View.GONE);
        }
        Helper.addClearErrorOnTextChangeTextWatcher(binding.eventsCreatorIconTil);
    }

    private void setupViews() {
        binding.eventsCreatorCancel.setOnClickListener(Helper.getBackPressedClickListener(requireActivity()));
        binding.eventsCreatorSave.setOnClickListener(v -> save());
        binding.eventsCreatorChooseicon.setOnClickListener(v -> showIconSelectorDialog());
    }

    private void showIconSelectorDialog() {
        new IconSelectorDialog(requireActivity(), binding.eventsCreatorIcon).show();
    }

    private void save() {
        if (!filledIn()) {
            SketchwareUtil.toast(Helper.getResString(R.string.events_manager_required_fields_empty));
            return;
        }
        if (!OldResourceIdMapper.isValidIconId(Helper.getText(binding.eventsCreatorIcon))) {
            binding.eventsCreatorIconTil.setError(Helper.getResString(R.string.invalid_icon_id));
            binding.eventsCreatorIcon.requestFocus();
            return;
        }
        ArrayList<HashMap<String, Object>> arrayList = null;
        String concat = FileUtil.getExternalStorageDir().concat("/.sketchware/data/system/events.json");
        if (FileUtil.isExistFile(concat)) {
            arrayList = getGson().fromJson(FileUtil.readFile(concat), Helper.TYPE_MAP_LIST);
        }
        if (arrayList == null) {
            arrayList = new ArrayList<>();
        }
        HashMap<String, Object> hashMap = new HashMap<>();
        if (isEdit) {
            hashMap = arrayList.get(figureP(_name));
        }
        hashMap.put("name", Helper.getText(binding.eventsCreatorEventname));
        hashMap.put("var", Helper.getText(binding.eventsCreatorVarname));
        if (isActivityEvent) {
            hashMap.put("listener", "");
        } else {
            hashMap.put("listener", lisName);
        }
        hashMap.put("icon", Helper.getText(binding.eventsCreatorIcon));
        hashMap.put("description", Helper.getText(binding.eventsCreatorDesc));
        hashMap.put("parameters", Helper.getText(binding.eventsCreatorParams));
        hashMap.put("code", Helper.getText(binding.eventsCreatorCode));
        hashMap.put("headerSpec", Helper.getText(binding.eventsCreatorSpec));
        if (!isEdit) {
            arrayList.add(hashMap);
        }
        FileUtil.writeFile(concat, getGson().toJson(arrayList));
        EventsHandler.refreshCachedCustomEvents();
        oq.refreshActivityEvents();
        SketchwareUtil.toast(Helper.getResString(R.string.common_word_saved));
        getParentFragmentManager().popBackStack();
    }

    private int figureP(String str) {
        String concat = FileUtil.getExternalStorageDir().concat("/.sketchware/data/system/events.json");
        if (FileUtil.isExistFile(concat)) {
            ArrayList<HashMap<String, Object>> arrayList = getGson().fromJson(FileUtil.readFile(concat), Helper.TYPE_MAP_LIST);
            if (arrayList != null) {
                for (int i = 0; i < arrayList.size(); i++) {
                    if (str.equals(arrayList.get(i).get("name"))) {
                        return i;
                    }
                }
            }
        }
        return 0;
    }

    private void setToolbar() {
        configureToolbar(binding.toolbar);

        if (isEdit) {
            binding.toolbar.setTitle(R.string.common_word_event_properties);
            binding.toolbar.setSubtitle(event_name);
        } else if (isActivityEvent) {
            binding.toolbar.setTitle(R.string.events_manager_new_activity_event);
        } else {
            binding.toolbar.setTitle(R.string.common_word_new_event);
            binding.toolbar.setSubtitle(lisName);
        }
    }
}
