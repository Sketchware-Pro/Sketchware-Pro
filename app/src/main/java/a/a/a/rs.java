package a.a.a;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Pair;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.besome.sketch.beans.BlockBean;
import com.besome.sketch.beans.ComponentBean;
import com.besome.sketch.beans.EventBean;
import com.besome.sketch.beans.MoreBlockCollectionBean;
import com.besome.sketch.beans.ProjectFileBean;
import com.besome.sketch.beans.ViewBean;
import com.besome.sketch.editor.LogicEditorActivity;
import com.besome.sketch.editor.event.AddEventActivity;
import com.besome.sketch.lib.base.CollapsibleViewHolder;
import com.besome.sketch.lib.ui.CollapsibleButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import mod.hey.studios.moreblock.ReturnMoreblockManager;
import mod.hey.studios.moreblock.importer.MoreblockImporterDialog;
import mod.hey.studios.util.Helper;
import mod.jbk.editor.manage.MoreblockImporter;
import pro.sketchware.R;
import pro.sketchware.databinding.FrLogicListBinding;
import pro.sketchware.databinding.FrLogicListItemBinding;

public class rs extends qA implements View.OnClickListener, MoreblockImporterDialog.CallBack {

    private FrLogicListBinding binding;
    private ProjectFileBean currentActivity;
    private EventAdapter eventAdapter;
    private HashMap<Integer, ArrayList<EventBean>> events;
    private ArrayList<EventBean> moreBlocks;
    private ArrayList<EventBean> viewEvents;
    private ArrayList<EventBean> componentEvents;
    private ArrayList<EventBean> activityEvents;
    private ArrayList<EventBean> drawerViewEvents;
    private String sc_id;
    private final ActivityResultLauncher<Intent> addEventLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
            result -> refreshEvents());
    private final ActivityResultLauncher<Intent> openEvent = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
        // in case any Events were added, e.g. a new MoreBlock
        refreshEvents();
    });

    public static int a(int i) {
        return switch (i) {
            case 0 -> R.drawable.ic_mtrl_lifecycle;
            case 1 -> R.drawable.ic_mtrl_devices;
            case 2 -> R.drawable.ic_mtrl_component;
            case 3 -> R.drawable.ic_drawer;
            case 4 -> R.drawable.ic_mtrl_block;
            default -> 0;
        };
    }

    public static String a(Context context, int i) {
        return switch (i) {
            case 0 -> context.getString(R.string.common_word_activity);
            case 1 -> context.getString(R.string.common_word_view);
            case 2 -> context.getString(R.string.common_word_component);
            case 3 -> context.getString(R.string.common_word_drawer);
            case 4 -> context.getString(R.string.common_word_moreblock);
            default -> "";
        };
    }

    private int getPaletteIndex(int id) {
        if (id == R.id.activity) {
            return 0;
        } else if (id == R.id.view) {
            return 1;
        } else if (id == R.id.component) {
            return 2;
        } else if (id == R.id.drawer) {
            return 3;
        } else if (id == R.id.moreblock) {
            return 4;
        }
        return -1;
    }

    private int getPaletteIndex() {
        if (binding == null) {
            return -1;
        }
        return getPaletteIndex(binding.palette.getSelectedItemId());
    }

    @Override
    public void onClick(View v) {
        if (!UiUtils.a() && v.getId() == R.id.fab) {
            Intent intent = new Intent(requireActivity().getApplicationContext(), AddEventActivity.class);
            intent.putExtra("sc_id", sc_id);
            intent.putExtra("project_file", currentActivity);
            intent.putExtra("category_index", getPaletteIndex());
            addEventLauncher.launch(intent);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FrLogicListBinding.inflate(inflater, container, false);
        initialize();
        if (savedInstanceState != null) {
            sc_id = savedInstanceState.getString("sc_id");
        } else {
            sc_id = requireActivity().getIntent().getStringExtra("sc_id");
        }
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (binding != null) {
            binding.eventList.setAdapter(null);
        }
        binding = null;
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        outState.putString("sc_id", sc_id);
        super.onSaveInstanceState(outState);
    }

    public ProjectFileBean getCurrentActivity() {
        return currentActivity;
    }

    public void setCurrentActivity(ProjectFileBean projectFileBean) {
        currentActivity = projectFileBean;
    }

    public void refreshEvents() {
        if (currentActivity != null && binding != null) {
            moreBlocks.clear();
            viewEvents.clear();
            componentEvents.clear();
            activityEvents.clear();
            drawerViewEvents.clear();
            for (Pair<String, String> moreBlock : jC.a(sc_id).i(currentActivity.getJavaName())) {
                EventBean eventBean = new EventBean(EventBean.EVENT_TYPE_ETC, -1, moreBlock.first, "moreBlock");
                eventBean.initValue();
                moreBlocks.add(eventBean);
            }
            EventBean eventBean2 = new EventBean(EventBean.EVENT_TYPE_ACTIVITY, -1, "onCreate", "initializeLogic");
            eventBean2.initValue();
            activityEvents.add(eventBean2);
            for (EventBean eventBean : jC.a(sc_id).g(currentActivity.getJavaName())) {
                eventBean.initValue();
                int i = eventBean.eventType;
                if (i == EventBean.EVENT_TYPE_VIEW) {
                    viewEvents.add(eventBean);
                } else if (i == EventBean.EVENT_TYPE_COMPONENT) {
                    componentEvents.add(eventBean);
                } else if (i == EventBean.EVENT_TYPE_ACTIVITY) {
                    activityEvents.add(eventBean);
                } else if (i == EventBean.EVENT_TYPE_DRAWER_VIEW) {
                    drawerViewEvents.add(eventBean);
                }
            }
            if (getPaletteIndex() == -1) {
                eventAdapter.a(events.get(0));
                binding.palette.setSelectedItemId(R.id.activity);
            }
            if (getPaletteIndex() == 4) {
                binding.tvImport.setVisibility(View.VISIBLE);
            } else {
                binding.tvImport.setVisibility(View.GONE);
            }
            if (eventAdapter != null) {
                eventAdapter.a(events.get(getPaletteIndex()));
                eventAdapter.notifyDataSetChanged();
                restoreSearchState();
            }
        }
    }

    private void restoreSearchState() {
        if (eventAdapter != null && binding != null) {
            String currentQuery = eventAdapter.getCurrentSearchQuery();
            if (!currentQuery.isEmpty()) {
                binding.searchEvents.setText(currentQuery);
                binding.searchEvents.setSelection(currentQuery.length());
                if (binding.searchContainer.getVisibility() != View.VISIBLE) {
                    binding.searchContainer.setVisibility(View.VISIBLE);
                }
            }
        }
    }

    private void deleteMoreBlock(EventBean moreBlock, int position) {
        if (jC.a(sc_id).f(currentActivity.getJavaName(), moreBlock.targetId)) {
            bB.b(requireContext(), getString(R.string.logic_editor_message_currently_used_block), 0).show();
        } else {
            jC.a(sc_id).n(currentActivity.getJavaName(), moreBlock.targetId);
            bB.a(requireContext(), getString(R.string.common_message_complete_delete), 0).show();
            events.get(getPaletteIndex()).remove(position);
            eventAdapter.refreshAfterDelete();
        }
    }

    public void c() {
        if (currentActivity != null) {
            for (Map.Entry<Integer, ArrayList<EventBean>> entry : events.entrySet()) {
                for (EventBean bean : entry.getValue()) {
                    bean.initValue();
                }
            }
            eventAdapter.notifyDataSetChanged();
        }
    }

    private void initialize() {
        RecyclerView eventList = binding.eventList;
        binding.palette.setOnItemSelectedListener(
                item -> {
                    initializeEvents(events.get(getPaletteIndex(item.getItemId())));
                    if (getPaletteIndex(item.getItemId()) == 4) {
                        binding.tvImport.setVisibility(View.VISIBLE);
                    } else {
                        binding.tvImport.setVisibility(View.GONE);
                    }
                    eventAdapter.a(events.get(getPaletteIndex(item.getItemId())));
                    eventAdapter.notifyDataSetChanged();
                    return true;
                });
        binding.tvNoEvents.setVisibility(View.GONE);
        binding.tvNoEvents.setText(R.string.event_message_no_events);
        eventList.setLayoutManager(new LinearLayoutManager(null, RecyclerView.VERTICAL, false));
        eventAdapter = new EventAdapter();
        eventList.setAdapter(eventAdapter);
        binding.fab.setOnClickListener(this);
        events = new HashMap<>();
        moreBlocks = new ArrayList<>();
        viewEvents = new ArrayList<>();
        componentEvents = new ArrayList<>();
        activityEvents = new ArrayList<>();
        drawerViewEvents = new ArrayList<>();
        events.put(0, activityEvents);
        events.put(1, viewEvents);
        events.put(2, componentEvents);
        events.put(3, drawerViewEvents);
        events.put(4, moreBlocks);
        binding.tvImport.setText(R.string.logic_button_import_more_block);
        binding.tvImport.setOnClickListener(v -> showImportMoreBlockFromCollectionsDialog());
        setupSearchAndSort();
    }

    private void setupSearchAndSort() {
        binding.searchEvents.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (eventAdapter != null) {
                    eventAdapter.filterEvents(s.toString());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.searchContainer.setEndIconOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(requireContext(), v);
            popup.getMenuInflater().inflate(R.menu.logic_sort_menu, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
                if (id == R.id.sort_default) {
                    if (eventAdapter != null) eventAdapter.setSortMode(0);
                    return true;
                } else if (id == R.id.sort_alphabetical) {
                    if (eventAdapter != null) eventAdapter.setSortMode(1);
                    return true;
                }
                return false;
            });
            popup.show();
        });
    }

    public boolean isSearchBarVisible() {
        return binding != null && binding.searchContainer.getVisibility() == View.VISIBLE;
    }

    public void toggleSearchBar() {
        if (binding == null) return;
        
        if (binding.searchContainer.getVisibility() == View.VISIBLE) {
            binding.searchContainer.setVisibility(View.GONE);
            binding.searchEvents.setText("");
            binding.searchEvents.clearFocus();
            InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(binding.searchEvents.getWindowToken(), 0);
            }
        } else {
            binding.searchContainer.setVisibility(View.VISIBLE);
            binding.searchEvents.requestFocus();
            InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(binding.searchEvents, InputMethodManager.SHOW_IMPLICIT);
            }
        }
    }

    public void hideSearchKeyboard() {
        if (binding == null || getView() == null) {
            return;
        }
        if (binding.searchEvents.hasFocus()) {
            binding.searchEvents.clearFocus();
        }
        InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(getView().getWindowToken(), 0);
        }
    }

    private void showSaveMoreBlockToCollectionsDialog(int moreBlockPosition) {
        MaterialAlertDialogBuilder aBVar = new MaterialAlertDialogBuilder(requireActivity());
        aBVar.setTitle(R.string.logic_more_block_favorites_save_title);
        aBVar.setIcon(R.drawable.ic_bookmark_red_48dp);
        View a2 = wB.a(requireContext(), R.layout.property_popup_save_to_favorite);
        ((TextView) a2.findViewById(R.id.tv_favorites_guide)).setText(R.string.logic_more_block_favorites_save_guide);
        EditText editText = a2.findViewById(R.id.ed_input);
        editText.setPrivateImeOptions("defaultInputmode=english;");
        editText.setLines(1);
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editText.setImeOptions(EditorInfo.IME_ACTION_DONE);
        NB nb = new NB(requireContext(), a2.findViewById(R.id.ti_input), Pp.h().g());
        aBVar.setView(a2);
        aBVar.setPositiveButton(R.string.common_word_save, (v, which) -> {
            if (nb.b()) {
                saveMoreBlockToCollection(Helper.getText(editText), moreBlocks.get(moreBlockPosition));
                UiUtils.a(requireContext(), editText);
                v.dismiss();
            }
        });
        aBVar.setNegativeButton(R.string.common_word_cancel, (v, which) -> {
            UiUtils.a(requireContext(), editText);
            v.dismiss();
        });
        aBVar.show();
    }

    private void resetEvent(EventBean event) {
        eC a2 = jC.a(sc_id);
        String javaName = currentActivity.getJavaName();
        a2.a(javaName, event.targetId + "_" + event.eventName, new ArrayList<>());
        bB.a(requireContext(), getString(R.string.common_message_complete_reset), 0).show();
    }

    @Override
    public void onSelected(MoreBlockCollectionBean bean) {
        new MoreblockImporter(requireActivity(), sc_id, currentActivity).importMoreblock(bean, this::refreshEvents);
    }

    private void showImportMoreBlockFromCollectionsDialog() {
        ArrayList<MoreBlockCollectionBean> moreBlocksInCollections = Pp.h().f();
        new MoreblockImporterDialog(requireActivity(), moreBlocksInCollections, this).show();
    }

    private void deleteEvent(EventBean event, int position) {
        EventBean.deleteEvent(sc_id, event, currentActivity);
        bB.a(requireContext(), getString(R.string.common_message_complete_delete), 0).show();
        events.get(getPaletteIndex()).remove(position);
        eventAdapter.refreshAfterDelete();
    }

    private void initializeEvents(ArrayList<EventBean> events) {
        for (EventBean bean : events) {
            bean.initValue();
        }
    }

    private void openEvent(String targetId, String eventId, String description) {
        Intent intent = new Intent(requireActivity(), LogicEditorActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("sc_id", sc_id);
        intent.putExtra("id", targetId);
        intent.putExtra("event", eventId);
        intent.putExtra("project_file", currentActivity);
        intent.putExtra("event_text", description);
        openEvent.launch(intent);
    }

    private void saveMoreBlockToCollection(String moreBlockName, EventBean moreBlock) {
        String b2 = jC.a(sc_id).b(currentActivity.getJavaName(), moreBlock.targetId);
        eC a2 = jC.a(sc_id);
        String javaName = currentActivity.getJavaName();
        ArrayList<BlockBean> moreBlockBlocks = a2.a(javaName, moreBlock.targetId + "_" + moreBlock.eventName);

        boolean hasAnyBlocks = false;
        boolean failedToAddResourceToCollections = false;
        for (BlockBean next : moreBlockBlocks) {
            ArrayList<Gx> paramClassInfo = next.getParamClassInfo();
            if (!paramClassInfo.isEmpty()) {
                for (int i = 0; i < paramClassInfo.size(); i++) {
                    Gx gx = paramClassInfo.get(i);
                    String parameter = next.parameters.get(i);

                    if (gx.b("resource") || gx.b("resource_bg")) {
                        if (jC.d(sc_id).l(parameter) && !Op.g().b(parameter)) {
                            Op.g().a(sc_id, jC.d(sc_id).g(parameter));
                        }
                    } else if (gx.b("sound")) {
                        if (jC.d(sc_id).m(parameter) && !Qp.g().b(parameter)) {
                            try {
                                Qp.g().a(sc_id, jC.d(sc_id).j(parameter));
                            } catch (Exception unused) {
                                failedToAddResourceToCollections = true;
                            }
                        }
                    } else if (gx.b("font")) {
                        if (jC.d(sc_id).k(parameter) && !Np.g().b(parameter)) {
                            Np.g().a(sc_id, jC.d(sc_id).e(parameter));
                        }
                    }
                }
                hasAnyBlocks = true;
            }
        }
        if (hasAnyBlocks) {
            if (failedToAddResourceToCollections) {
                bB.b(requireContext(), getString(R.string.logic_more_block_message_missed_resource_exist), 0).show();
            } else {
                bB.a(requireContext(), getString(R.string.logic_more_block_message_resource_added), 0).show();
            }
        }
        try {
            Pp.h().a(moreBlockName, b2, moreBlockBlocks, true);
        } catch (Exception unused2) {
            bB.b(requireContext(), getString(R.string.common_error_failed_to_save), 0).show();
        }
    }

    private class EventAdapter extends RecyclerView.Adapter<EventAdapter.ViewHolder> {
        private ArrayList<EventBean> currentCategoryEvents = new ArrayList<>();
        private ArrayList<EventBean> filteredEvents = new ArrayList<>();
        private String searchQuery = "";
        private int sortMode = 0;

        @Override
        public int getItemCount() {
            return getActiveList().size();
        }

        private ArrayList<EventBean> getActiveList() {
            return searchQuery.isEmpty() ? currentCategoryEvents : filteredEvents;
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            EventBean eventBean = getActiveList().get(position);
            holder.itemBinding.tvTargetType.setVisibility(View.VISIBLE);
            holder.itemBinding.llPreview.setVisibility(View.VISIBLE);
            holder.itemBinding.imgPreview.setVisibility(View.VISIBLE);
            holder.itemBinding.imgPreview.setImageResource(oq.getEventIconResource(eventBean.eventName));
            holder.itemBinding.eventOption.showDelete();
            if (eventBean.eventType == EventBean.EVENT_TYPE_ETC) {
                holder.itemBinding.eventOption.showAddToCollection();
            } else {
                holder.itemBinding.eventOption.hideAddToCollection();
            }
            if (eventBean.eventType == EventBean.EVENT_TYPE_ACTIVITY) {
                if (eventBean.eventName.equals("initializeLogic")) {
                    holder.itemBinding.eventOption.hideDelete();
                }
                holder.itemBinding.tvTargetId.setText(eventBean.targetId);
                holder.itemBinding.tvEventType.setBackgroundResource(oq.getEventIconResource(eventBean.eventName));
                holder.itemBinding.tvEventName.setText(eventBean.eventName);
                holder.itemBinding.tvEventText.setText(oq.getEventName(eventBean.eventName));
                holder.itemBinding.imgIcon.setImageResource(R.drawable.ic_mtrl_code);
                holder.itemBinding.imgPreview.setVisibility(View.GONE);
                holder.itemBinding.tvTargetType.setVisibility(View.GONE);
            } else {
                holder.itemBinding.imgIcon.setImageResource(EventBean.getEventIconResource(eventBean.eventType, eventBean.targetType));
                if (eventBean.eventType == EventBean.EVENT_TYPE_VIEW) {
                    holder.itemBinding.tvTargetType.setText(ViewBean.getViewTypeName(eventBean.targetType));
                } else if (eventBean.eventType == EventBean.EVENT_TYPE_DRAWER_VIEW) {
                    holder.itemBinding.tvTargetType.setText(ViewBean.getViewTypeName(eventBean.targetType));
                } else if (eventBean.eventType == EventBean.EVENT_TYPE_COMPONENT) {
                    holder.itemBinding.tvTargetType.setText(ComponentBean.getComponentName(requireContext(), eventBean.targetType));
                } else if (eventBean.eventType == EventBean.EVENT_TYPE_ETC) {
                    holder.itemBinding.imgIcon.setImageResource(R.drawable.ic_mtrl_code);
                    holder.itemBinding.tvTargetType.setVisibility(View.GONE);
                    holder.itemBinding.imgPreview.setVisibility(View.GONE);
                }
                if (eventBean.targetId.equals("_fab")) {
                    holder.itemBinding.tvTargetId.setText("fab");
                } else {
                    holder.itemBinding.tvTargetId.setText(ReturnMoreblockManager.getMbName(eventBean.targetId));
                }
                holder.itemBinding.tvEventType.setText(EventBean.getEventTypeName(eventBean.eventType));
                holder.itemBinding.tvEventType.setBackgroundResource(EventBean.getEventTypeBgRes(eventBean.eventType));
                holder.itemBinding.tvEventName.setText(eventBean.eventName);
                holder.itemBinding.tvEventText.setText(oq.getEventName(eventBean.eventName));
                if (eventBean.eventType == EventBean.EVENT_TYPE_ETC) {
                    holder.itemBinding.tvEventText.setText(ReturnMoreblockManager.getMbTypeList(eventBean.targetId));
                }
            }
            if (eventBean.isCollapsed) {
                holder.itemBinding.eventOptionLayout.setVisibility(View.GONE);
                holder.itemBinding.imgMenu.setRotation(0);
            } else {
                holder.itemBinding.eventOptionLayout.setVisibility(View.VISIBLE);
                holder.itemBinding.imgMenu.setRotation(-180);
            }
            if (eventBean.isConfirmation) {
                if (holder.shouldAnimateNextTransformation()) {
                    holder.itemBinding.eventOption.showConfirmation();
                    holder.setAnimateNextTransformation(false);
                } else {
                    holder.itemBinding.eventOption.showConfirmationWithoutAnimation();
                }
            } else {
                if (holder.shouldAnimateNextTransformation()) {
                    holder.itemBinding.eventOption.hideConfirmation();
                } else {
                    holder.itemBinding.eventOption.hideConfirmationWithoutAnimation();
                }
            }
            holder.itemBinding.eventOptionLayout.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
        }

        public void a(ArrayList<EventBean> arrayList) {
            currentCategoryEvents = arrayList;
            String previousQuery = searchQuery;
            searchQuery = "";
            filteredEvents.clear();
            
            if (!previousQuery.isEmpty()) {
                searchQuery = previousQuery;
                applyFilterAndSort();
            } else {
                applySorting();
                updateEmptyState();
            }
        }

        public void filterEvents(String query) {
            searchQuery = query.toLowerCase().trim();
            applyFilterAndSort();
        }

        public String getCurrentSearchQuery() {
            return searchQuery;
        }

        public void setSortMode(int mode) {
            sortMode = mode;
            applyFilterAndSort();
        }

        public void refreshAfterDelete() {
            if (!searchQuery.isEmpty()) {
                applyFilterAndSort();
            } else {
                updateEmptyState();
                notifyDataSetChanged();
            }
        }

        private void applyFilterAndSort() {
            filteredEvents.clear();

            if (!searchQuery.isEmpty()) {
                for (EventBean event : currentCategoryEvents) {
                    String eventName = event.eventName.toLowerCase();
                    String targetId = event.targetId.toLowerCase();
                    if (eventName.contains(searchQuery) || targetId.contains(searchQuery)) {
                        filteredEvents.add(event);
                    }
                }
            }

            applySorting();
            updateEmptyState();
            notifyDataSetChanged();
        }

        private void applySorting() {
            ArrayList<EventBean> listToSort = getActiveList();
            if (listToSort.isEmpty()) return;

            if (sortMode == 1) {
                Collections.sort(listToSort, (a, b) -> 
                    a.eventName.compareToIgnoreCase(b.eventName));
            }
        }

        private void updateEmptyState() {
            if (getActiveList().isEmpty()) {
                binding.tvNoEvents.setVisibility(View.VISIBLE);
            } else {
                binding.tvNoEvents.setVisibility(View.GONE);
            }
        }

        @Override
        @NonNull
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(FrLogicListItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        private class ViewHolder extends CollapsibleViewHolder {
            public final FrLogicListItemBinding itemBinding;

            public ViewHolder(FrLogicListItemBinding itemBinding) {
                super(itemBinding.getRoot(), 200);
                this.itemBinding = itemBinding;
                itemBinding.eventOption.setButtonOnClickListener(v -> {
                    if (!UiUtils.a()) {
                        int position = getBindingAdapterPosition();
                        if (position == RecyclerView.NO_POSITION || position >= getActiveList().size()) {
                            return;
                        }
                        EventBean eventBean = getActiveList().get(position);
                        if (v instanceof CollapsibleButton button) {
                            setAnimateNextTransformation(true);
                            int id = button.getButtonId();
                            if (id == 2) {
                                eventBean.buttonPressed = id;
                                eventBean.isConfirmation = false;
                                eventBean.isCollapsed = false;
                                notifyItemChanged(position);
                                showSaveMoreBlockToCollectionsDialog(position);
                            } else {
                                eventBean.buttonPressed = id;
                                eventBean.isConfirmation = true;
                                notifyItemChanged(position);
                            }
                        } else {
                            if (v.getId() == R.id.confirm_no) {
                                eventBean.isConfirmation = false;
                                setAnimateNextTransformation(true);
                                notifyItemChanged(position);
                            } else if (v.getId() == R.id.confirm_yes) {
                                if (eventBean.buttonPressed == 0) {
                                    eventBean.isConfirmation = false;
                                    eventBean.isCollapsed = true;
                                    setAnimateNextTransformation(true);
                                    resetEvent(eventBean);
                                    notifyItemChanged(position);
                                } else if (eventBean.buttonPressed == 1) {
                                    eventBean.isConfirmation = false;
                                    int originalPosition = currentCategoryEvents.indexOf(eventBean);
                                    if (getPaletteIndex() != 4) {
                                        deleteEvent(eventBean, originalPosition);
                                    } else {
                                        deleteMoreBlock(eventBean, originalPosition);
                                    }
                                }
                                binding.fab.show();
                            }
                        }
                    }
                });
                onDoneInitializingViews();
                itemBinding.getRoot().setOnClickListener(v -> {
                    if (!UiUtils.a()) {
                        int position = getBindingAdapterPosition();
                        if (position == RecyclerView.NO_POSITION || position >= getActiveList().size()) {
                            return;
                        }
                        EventBean eventBean = getActiveList().get(position);
                        openEvent(eventBean.targetId, eventBean.eventName, Helper.getText(itemBinding.tvEventText));
                    }
                });
            }

            @Override
            protected boolean isCollapsed() {
                int position = getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION || position >= getActiveList().size()) {
                    return false;
                }
                return getActiveList().get(position).isCollapsed;
            }

            @Override
            protected void setIsCollapsed(boolean isCollapsed) {
                int position = getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION || position >= getActiveList().size()) {
                    return;
                }
                getActiveList().get(position).isCollapsed = isCollapsed;
            }

            @NonNull
            @Override
            protected ViewGroup getOptionsLayout() {
                return itemBinding.eventOptionLayout;
            }

            @NonNull
            @Override
            protected Set<? extends View> getOnClickCollapseTriggerViews() {
                return Set.of(itemBinding.imgMenu);
            }

            @NonNull
            @Override
            protected Set<? extends View> getOnLongClickCollapseTriggerViews() {
                return Set.of(itemBinding.getRoot());
            }
        }
    }
}
