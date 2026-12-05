package com.besome.sketch.editor.event;

import pro.sketchware.R;

import android.animation.Animator;
import android.content.Intent;
import android.os.Bundle;
import android.util.Pair;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import com.besome.sketch.beans.ComponentBean;
import com.besome.sketch.beans.EventBean;
import com.besome.sketch.beans.ProjectFileBean;
import com.besome.sketch.beans.ViewBean;
import com.besome.sketch.editor.makeblock.MoreBlockBuilderView;
import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;

import a.a.a.Ox;
import a.a.a.bB;
import a.a.a.gB;
import a.a.a.jC;
import a.a.a.jq;
import a.a.a.UiUtils;
import a.a.a.oq;
import a.a.a.rs;
import a.a.a.wB;
import dev.chrisbanes.insetter.Insetter;
import extensions.anbui.daydream.library.DRFeatureManager;
import mod.hilal.saif.events.EventsHandler;
import pro.sketchware.databinding.FrLogicListCategoryIconItemBinding;
import pro.sketchware.databinding.FrLogicListItemAddeventBinding;
import pro.sketchware.databinding.FrLogicListPreviewWithEventItemBinding;
import pro.sketchware.databinding.LogicPopupAddEventBinding;

public class AddEventActivity extends BaseAppCompatActivity implements View.OnClickListener {
    private ArrayList<EventBean> addableDrawerViewEvents;
    private ArrayList<EventBean> eventsToAdd;
    private boolean C;
    private int categoryIndex;
    private MoreBlockBuilderView moreBlockView;
    private String sc_id;
    private ProjectFileBean projectFile;
    private CategoryAdapter categoryAdapter;
    private EventAdapter eventAdapter;
    private EventsToAddAdapter eventsToAddAdapter;
    private HashMap<Integer, ArrayList<EventBean>> categories;
    private ArrayList<EventBean> addableEtcEvents;
    private ArrayList<EventBean> addableViewEvents;
    private ArrayList<EventBean> addableComponentEvents;
    private ArrayList<EventBean> addableActivityEvents;
    private ArrayList<EventBean> addableCustomViewEvents;

    private LogicPopupAddEventBinding binding;

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.ani_fade_in, R.anim.ani_fade_out);
    }

    private void l() {
        if (eventsToAdd.isEmpty() && !C) {
            C = true;
            gB.a(binding.eventsPreview, 300, new Animator.AnimatorListener() {
                @Override
                public void onAnimationStart(@NonNull Animator animation) {
                }

                @Override
                public void onAnimationEnd(@NonNull Animator animation) {
                    binding.eventsPreview.setVisibility(View.GONE);
                }

                @Override
                public void onAnimationCancel(@NonNull Animator animation) {
                }

                @Override
                public void onAnimationRepeat(@NonNull Animator animation) {
                }
            });
        } else if (!eventsToAdd.isEmpty() && C) {
            C = false;
            binding.eventsPreview.setVisibility(View.VISIBLE);
            gB.b(binding.eventsPreview, 300, null);
        }
    }

    private void initialize() {
        // Re-read the custom Events / Listeners so that Events created in the
        // Event Manager are available without restarting the app
        EventsHandler.refreshCachedCustomEvents();
        EventsHandler.refreshCachedCustomListeners();
        oq.refreshActivityEvents();

        addableEtcEvents.clear();
        addableActivityEvents.clear();
        addableComponentEvents.clear();
        addableDrawerViewEvents.clear();
        addableViewEvents.clear();
        eventsToAdd.clear();

        for (var activityEvent : oq.getAllActivityEvents()) {
            if (activityEvent.equals("shizukuOnRequestPermissionResult") && !DRFeatureManager.isShizukuEnabled(sc_id, projectFile.fileName)) {
                continue;
            }
            // "initializeLogic" is the implicit default event (targetId "onCreate") that
            // always exists; offering it again here would create a duplicate event whose
            // blocks compile into initialize(Bundle) instead of initializeLogic().
            if (activityEvent.equals("initializeLogic")) {
                continue;
            }

            boolean exists = false;
            for (var existingEvent : jC.a(sc_id).g(projectFile.getJavaName())) {
                if (existingEvent.eventType == EventBean.EVENT_TYPE_ACTIVITY
                        && activityEvent.equals(existingEvent.eventName)) {
                    exists = true;
                    break;
                }
            }

            if (!exists) {
                addableActivityEvents.add(new EventBean(EventBean.EVENT_TYPE_ACTIVITY, 0, activityEvent, activityEvent));
            }
        }
        ArrayList<ViewBean> views = jC.a(sc_id).d(projectFile.getXmlName());
        ArrayList<ComponentBean> components = jC.a(sc_id).e(projectFile.getJavaName());
        if (views != null) {
            for (ViewBean view : views) {
                Set<String> toNotAdd = new Ox(new jq(), projectFile).readAttributesToReplace(view);
                for (String viewEvent : oq.getEventsForClass(view.getClassInfo())) {
                    boolean exists;
                    if (viewEvent.equals("onBindCustomView") && (view.customView.isEmpty()
                            || view.customView.equals("none"))) {
                        exists = true;
                    } else {
                        exists = false;
                        for (var existingEvent : jC.a(sc_id).g(projectFile.getJavaName())) {
                            if (existingEvent.eventType == EventBean.EVENT_TYPE_VIEW
                                    && view.id.equals(existingEvent.targetId)
                                    && viewEvent.equals(existingEvent.eventName)) {
                                exists = true;
                                break;
                            }
                        }
                    }

                    if (!exists && !toNotAdd.contains("android:id")) {
                        addableViewEvents.add(new EventBean(EventBean.EVENT_TYPE_VIEW, view.type, view.id, viewEvent));
                    }
                }
            }
        }
        if (components != null) {
            for (ComponentBean component : components) {
                for (String componentEvent : oq.getComponentEventsForClass(component.getClassInfo())) {
                    boolean exists = false;
                    for (var existingEvent : jC.a(sc_id).g(projectFile.getJavaName())) {
                        if (existingEvent.eventType == EventBean.EVENT_TYPE_COMPONENT
                                && component.componentId.equals(existingEvent.targetId)
                                && componentEvent.equals(existingEvent.eventName)) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        addableComponentEvents.add(new EventBean(EventBean.EVENT_TYPE_COMPONENT, component.type, component.componentId, componentEvent));
                    }
                }
            }
        }
        ViewBean fab;
        if (projectFile.hasActivityOption(ProjectFileBean.OPTION_ACTIVITY_FAB) && (fab = jC.a(sc_id).h(projectFile.getXmlName())) != null) {
            for (String fabEvent : oq.getEventsForClass(fab.getClassInfo())) {
                boolean exists = false;
                Set<String> toNotAdd = new Ox(new jq(), projectFile).readAttributesToReplace(fab);
                for (var existingFabEvent : jC.a(sc_id).g(projectFile.getJavaName())) {
                    if (existingFabEvent.eventType == EventBean.EVENT_TYPE_VIEW
                            && fab.id.equals(existingFabEvent.targetId)
                            && fabEvent.equals(existingFabEvent.eventName)) {
                        exists = true;
                        break;
                    }
                }
                if (!exists && !toNotAdd.contains("android:id")) {
                    addableViewEvents.add(new EventBean(EventBean.EVENT_TYPE_VIEW, fab.type, fab.id, fabEvent));
                }
            }
        }
        if (projectFile.hasActivityOption(ProjectFileBean.OPTION_ACTIVITY_DRAWER)) {
            ArrayList<ViewBean> drawerViews = jC.a(sc_id).d(projectFile.getDrawerXmlName());
            if (drawerViews != null) {
                for (ViewBean drawerView : drawerViews) {
                    Set<String> toNotAdd = new Ox(new jq(), projectFile).readAttributesToReplace(drawerView);
                    for (String drawerViewEvent : oq.getEventsForClass(drawerView.getClassInfo())) {
                        boolean exists = false;
                        for (var existingEvent : jC.a(sc_id).g(projectFile.getJavaName())) {
                            // Match the namespaced target too: NEW drawer events store
                            // "_drawer_" + id, legacy ones store the raw id - both mean
                            // "this drawer widget already has this event".
                            boolean sameTarget = drawerView.id.equals(existingEvent.targetId)
                                    || ("_drawer_" + drawerView.id).equals(existingEvent.targetId);
                            if (existingEvent.eventType == EventBean.EVENT_TYPE_DRAWER_VIEW
                                    && sameTarget
                                    && drawerViewEvent.equals(existingEvent.eventName)) {
                                exists = true;
                                break;
                            }
                        }
                        if (!exists && !toNotAdd.contains("android:id")) {
                            // Namespace the logic key: a main-XML view and a drawer view can
                            // share the same id, and both used to compile into the single
                            // <id>_<event> logic (blocks duplicated into both listeners,
                            // editing/deleting one destroying the other). The "_drawer_" prefix
                            // keeps the keys separate; Hx strips it when resolving the Event.
                            addableDrawerViewEvents.add(new EventBean(EventBean.EVENT_TYPE_DRAWER_VIEW, drawerView.type, "_drawer_" + drawerView.id, drawerViewEvent));
                        }
                    }
                }
            }
        }
        if (DRFeatureManager.isCustomViewBindingEnabled(sc_id) && addableCustomViewEvents != null) {
            addableCustomViewEvents.clear();
            ArrayList<ProjectFileBean> customViews = jC.b(sc_id).c();
            if (customViews != null) {
                for (ProjectFileBean customView : customViews) {
                    boolean exists = false;
                    for (var existingEvent : jC.a(sc_id).g(projectFile.getJavaName())) {
                        if (existingEvent.eventType == EventBean.EVENT_TYPE_CUSTOM_VIEW && customView.fileName.equals(existingEvent.targetId)) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        addableCustomViewEvents.add(new EventBean(EventBean.EVENT_TYPE_CUSTOM_VIEW, 0, customView.fileName, "onBindCustomView"));
                    }
                }
            }
        }
        if (categoryAdapter.lastSelectedCategory == -1) {
            eventAdapter.setEvents(categories.get(categoryIndex));
            categoryAdapter.lastSelectedCategory = categoryIndex;
            binding.tvCategory.setText(rs.a(getApplicationContext(), categoryIndex));
            if (categoryAdapter != null) {
                categoryAdapter.notifyItemChanged(categoryIndex);
            }
            if (categoryIndex == 4) {
                binding.moreblockLayout.setVisibility(View.VISIBLE);
                binding.emptyMessage.setVisibility(View.GONE);
                binding.eventList.setVisibility(View.GONE);
            } else {
                binding.moreblockLayout.setVisibility(View.GONE);
                binding.eventList.setVisibility(View.VISIBLE);
            }
        } else if (categoryAdapter.lastSelectedCategory >= 0 && categoryAdapter.lastSelectedCategory < categories.size()) {
            eventAdapter.setEvents(categories.get(categoryAdapter.lastSelectedCategory));
            if (categoryAdapter.lastSelectedCategory == 4) {
                binding.moreblockLayout.setVisibility(View.VISIBLE);
                binding.emptyMessage.setVisibility(View.GONE);
                binding.eventList.setVisibility(View.GONE);
            }
        }
        if (eventAdapter != null) {
            eventAdapter.notifyDataSetChanged();
        }
    }

    @Override
    public void onClick(View v) {
        boolean finished = false;
        if (!UiUtils.a()) {
            int id = v.getId();
            if (id == R.id.add_button) {
                if (!eventsToAdd.isEmpty() || !moreBlockView.a()) {
                    if (!moreBlockView.a()) {
                        if (!moreBlockView.b()) {
                            eventAdapter.setEvents(categories.get(4));
                            categoryAdapter.lastSelectedCategory = 4;
                            binding.tvCategory.setText(rs.a(getApplicationContext(), 4));
                            binding.emptyMessage.setVisibility(View.GONE);
                            binding.moreblockLayout.setVisibility(View.VISIBLE);
                            categoryAdapter.notifyDataSetChanged();
                            finished = true;
                        } else {
                            Pair<String, String> blockInformation = moreBlockView.getBlockInformation();
                            jC.a(sc_id).a(projectFile.getJavaName(), blockInformation.first, blockInformation.second);
                        }
                    }
                    if (!finished) {
                        for (EventBean eventBean : eventsToAdd) {
                            jC.a(sc_id).a(projectFile.getJavaName(), eventBean);
                        }
                        if (eventsToAdd.size() == 1) {
                            bB.a(getApplicationContext(), getApplicationContext().getString(R.string.event_message_new_event), bB.TOAST_NORMAL).show();
                        } else if (eventsToAdd.size() > 1) {
                            bB.a(getApplicationContext(), getApplicationContext().getString(R.string.event_message_new_events), bB.TOAST_NORMAL).show();
                        }
                        jC.a(sc_id).k();
                        setResult(RESULT_OK);
                        finish();
                    }
                }
            } else if (id == R.id.cancel_button) {
                setResult(RESULT_CANCELED);
                finish();
            }
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);
        binding = LogicPopupAddEventBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Insetter.builder()
                .marginBottom(WindowInsetsCompat.Type.ime(), false)
                .applyToView(binding.contentRoot);

        Intent intent = getIntent();
        if (savedInstanceState == null) {
            sc_id = intent.getStringExtra("sc_id");
            projectFile = intent.getParcelableExtra("project_file");
            categoryIndex = intent.getIntExtra("category_index", 0);
        } else {
            sc_id = savedInstanceState.getString("sc_id");
            projectFile = savedInstanceState.getParcelable("project_file");
            categoryIndex = savedInstanceState.getInt("category_index");
        }
        moreBlockView = new MoreBlockBuilderView(this);
        binding.moreblockLayout.addView(moreBlockView);
        binding.moreblockLayout.setVisibility(View.GONE);
        binding.addButton.setOnClickListener(this);
        binding.cancelButton.setOnClickListener(this);
        categories = new HashMap<>();
        addableEtcEvents = new ArrayList<>();
        addableViewEvents = new ArrayList<>();
        addableComponentEvents = new ArrayList<>();
        addableActivityEvents = new ArrayList<>();
        addableDrawerViewEvents = new ArrayList<>();
        categories.put(0, addableActivityEvents);
        categories.put(1, addableViewEvents);
        categories.put(2, addableComponentEvents);
        categories.put(3, addableDrawerViewEvents);
        categories.put(4, addableEtcEvents);
        if (DRFeatureManager.isCustomViewBindingEnabled(sc_id)) {
            addableCustomViewEvents = new ArrayList<>();
            categories.put(5, addableCustomViewEvents);
        } else if (categoryIndex == 5) {
            categoryIndex = 0;
        }
        binding.eventList.setLayoutManager(new LinearLayoutManager(getApplicationContext(), RecyclerView.VERTICAL, false));
        eventAdapter = new EventAdapter();
        binding.eventList.setAdapter(eventAdapter);
        categoryAdapter = new CategoryAdapter();
        binding.categoryList.setLayoutManager(new LinearLayoutManager(getApplicationContext(), RecyclerView.HORIZONTAL, false));
        binding.categoryList.setAdapter(categoryAdapter);
        ((SimpleItemAnimator) binding.categoryList.getItemAnimator()).setSupportsChangeAnimations(false);
        eventsToAddAdapter = new EventsToAddAdapter();
        binding.eventsPreview.setLayoutManager(new LinearLayoutManager(getApplicationContext(), RecyclerView.HORIZONTAL, false));
        binding.eventsPreview.setAdapter(eventsToAddAdapter);
        C = true;
        binding.eventsPreview.setVisibility(View.GONE);
        binding.emptyMessage.setVisibility(View.GONE);
        eventsToAdd = new ArrayList<>();
        binding.eventList.bringToFront();
        overridePendingTransition(R.anim.ani_fade_in, R.anim.ani_fade_out);
    }

    @Override
    public void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        moreBlockView.setFuncNameValidator(jC.a(sc_id).a(projectFile));
    }

    @Override
    public void onResume() {
        super.onResume();
        gB.a(binding.container, 500);
        if (projectFile != null) {
            initialize();
        }
    }

    @Override
    public void onSaveInstanceState(Bundle newState) {
        newState.putString("sc_id", sc_id);
        newState.putParcelable("project_file", projectFile);
        newState.putInt("category_index", categoryIndex);
        super.onSaveInstanceState(newState);
    }

    private class EventAdapter extends RecyclerView.Adapter<EventAdapter.ViewHolder> {
        private final ArrayList<EventBean> events = new ArrayList<>();
        private int lastSelectedEvent = -1;
        private boolean e;

        public EventAdapter() {
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            e = true;
            holder.binding.eventsPreview.removeAllViews();
            holder.binding.eventsPreview.setVisibility(View.VISIBLE);
            EventBean event = events.get(position);
            ImageView imageView = new ImageView(holder.itemView.getContext());
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            layoutParams.setMargins(0, 0, (int) wB.a(getApplicationContext(), 2.0f), 0);
            int a = (int) wB.a(getApplicationContext(), 16.0f);
            layoutParams.width = a;
            layoutParams.height = a;
            imageView.setLayoutParams(layoutParams);
            imageView.setImageResource(oq.getEventIconResource(event.eventName));
            imageView.setColorFilter(MaterialColors.getColor(imageView, com.google.android.material.R.attr.colorOutline));
            holder.binding.eventsPreview.addView(imageView);
            holder.binding.imgIcon.setImageResource(EventBean.getEventIconResource(event.eventType, event.targetType));
            int eventType = event.eventType;
            if (eventType == EventBean.EVENT_TYPE_ACTIVITY) {
                holder.binding.tvTargetType.setText(R.string.common_word_activity);
                holder.binding.eventsPreview.setVisibility(View.GONE);
            } else if (eventType == EventBean.EVENT_TYPE_VIEW) {
                holder.binding.tvTargetType.setText(ViewBean.getViewTypeName(event.targetType));
            } else if (eventType == EventBean.EVENT_TYPE_DRAWER_VIEW) {
                holder.binding.tvTargetType.setText(ViewBean.getViewTypeName(event.targetType));
            } else if (eventType == EventBean.EVENT_TYPE_COMPONENT) {
                holder.binding.tvTargetType.setText(ComponentBean.getComponentName(getApplicationContext(), event.targetType));
            } else if (eventType == EventBean.EVENT_TYPE_ETC) {
                holder.binding.eventsPreview.setVisibility(View.GONE);
            }
            if (event.targetId.equals("_fab")) {
                holder.binding.tvTargetId.setText("fab");
            } else {
                holder.binding.tvTargetId.setText(event.targetId);
            }
            holder.binding.tvEventName.setText(oq.getEventName(event.eventName));
            holder.binding.checkbox.setChecked(event.isSelected);
            e = false;
        }

        @Override
        @NonNull
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(FrLogicListItemAddeventBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public int getItemCount() {
            return events.size();
        }

        private void setEvents(ArrayList<EventBean> events) {
            if (events.isEmpty()) {
                binding.emptyMessage.setVisibility(View.VISIBLE);
            } else {
                binding.emptyMessage.setVisibility(View.GONE);
                binding.eventList.setVisibility(View.VISIBLE);
            }
            this.events.clear();
            this.events.addAll(events);
        }

        private class ViewHolder extends RecyclerView.ViewHolder {
            public final FrLogicListItemAddeventBinding binding;

            public ViewHolder(FrLogicListItemAddeventBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
                binding.getRoot().setOnClickListener(v -> {
                    if (!UiUtils.a()) {
                        lastSelectedEvent = getLayoutPosition();
                        if (lastSelectedEvent < 0 || lastSelectedEvent >= events.size()) return;
                        EventBean event = events.get(lastSelectedEvent);
                        if (event.isSelected) {
                            event.isSelected = false;
                            eventsToAdd.remove(event);
                            l();
                            eventsToAddAdapter.notifyItemRemoved(eventsToAddAdapter.getItemCount());
                        } else {
                            event.isSelected = true;
                            eventsToAdd.add(event);
                            l();
                            eventsToAddAdapter.notifyItemInserted(eventsToAddAdapter.getItemCount());
                        }
                        if (!e) {
                            notifyItemChanged(lastSelectedEvent);
                        }
                    }
                });
                binding.checkbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    lastSelectedEvent = getLayoutPosition();
                    if (lastSelectedEvent < 0 || lastSelectedEvent >= events.size()) return;
                    EventBean event = events.get(lastSelectedEvent);
                    if (!event.isSelected && isChecked) {
                        event.isSelected = true;
                        eventsToAdd.add(event);
                        l();
                        eventsToAddAdapter.notifyItemInserted(eventsToAddAdapter.getItemCount());
                    } else if (event.isSelected && !isChecked) {
                        event.isSelected = false;
                        eventsToAdd.remove(event);
                        eventsToAddAdapter.notifyItemRemoved(eventsToAddAdapter.getItemCount());
                        l();
                    }
                    if (!e) {
                        notifyItemChanged(lastSelectedEvent);
                    }
                });
            }
        }
    }

    private class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {
        private int lastSelectedCategory = -1;

        public CategoryAdapter() {
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.binding.imgIcon.setImageResource(rs.a(position));
            if (lastSelectedCategory == position) {
                holder.binding.container.setBackgroundResource(R.drawable.border_top_corner_white_no_stroke);
                holder.binding.imgIcon.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f).start();
                holder.binding.container.animate().translationY(0.0f).start();
            } else {
                holder.binding.container.setBackgroundResource(R.drawable.border_top_corner_grey_no_stroke);
                holder.binding.imgIcon.animate().scaleX(0.8f).scaleY(0.8f).alpha(0.6f).start();
                holder.binding.container.setTranslationY(wB.a(getApplicationContext(), 12.0f));
            }
        }

        @Override
        @NonNull
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            FrLogicListCategoryIconItemBinding binding = FrLogicListCategoryIconItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            binding.getRoot().setLayoutParams(new RecyclerView.LayoutParams(parent.getMeasuredWidth() / getItemCount(), (int) wB.a(getApplicationContext(), 44.0f)));
            binding.getRoot().setTranslationY(wB.a(getApplicationContext(), 12.0f));
            binding.imgIcon.setAlpha(0.6f);
            binding.imgIcon.setScaleX(0.8f);
            binding.imgIcon.setScaleY(0.8f);
            return new ViewHolder(binding);
        }

        @Override
        public int getItemCount() {
            return categories.size();
        }

        private class ViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener {
            public final FrLogicListCategoryIconItemBinding binding;

            public ViewHolder(FrLogicListCategoryIconItemBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
                binding.getRoot().setOnClickListener(this);
            }

            @Override
            public void onClick(View v) {
                if (getLayoutPosition() != -1) {
                    int layoutPosition = getLayoutPosition();
                    if (layoutPosition != lastSelectedCategory) {
                        lastSelectedCategory = getLayoutPosition();
                        notifyDataSetChanged();
                        AddEventActivity.this.binding.tvCategory.setText(rs.a(getApplicationContext(), lastSelectedCategory));
                        if (lastSelectedCategory == 4) {
                            AddEventActivity.this.binding.moreblockLayout.setVisibility(View.VISIBLE);
                            AddEventActivity.this.binding.emptyMessage.setVisibility(View.GONE);
                        } else {
                            AddEventActivity.this.binding.moreblockLayout.setVisibility(View.GONE);
                            eventAdapter.setEvents(categories.get(lastSelectedCategory));
                            eventAdapter.notifyDataSetChanged();
                        }
                    }
                }
            }
        }
    }

    private class EventsToAddAdapter extends RecyclerView.Adapter<EventsToAddAdapter.ViewHolder> {
        public EventsToAddAdapter() {
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.binding.llImgEvent.setVisibility(View.VISIBLE);
            EventBean event = eventsToAdd.get(position);
            int eventType = event.eventType;
            if (eventType == EventBean.EVENT_TYPE_ACTIVITY) {
                holder.binding.llImgEvent.setVisibility(View.GONE);
            } else if (eventType == EventBean.EVENT_TYPE_ETC) {
                holder.binding.llImgEvent.setVisibility(View.GONE);
            }
            holder.binding.imgIcon.setImageResource(EventBean.getEventIconResource(event.eventType, event.targetType));
            holder.binding.imgEvent.setImageResource(oq.getEventIconResource(event.eventName));
        }

        @Override
        @NonNull
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(FrLogicListPreviewWithEventItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public int getItemCount() {
            return eventsToAdd.size();
        }

        private static class ViewHolder extends RecyclerView.ViewHolder {
            public final FrLogicListPreviewWithEventItemBinding binding;

            public ViewHolder(FrLogicListPreviewWithEventItemBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
