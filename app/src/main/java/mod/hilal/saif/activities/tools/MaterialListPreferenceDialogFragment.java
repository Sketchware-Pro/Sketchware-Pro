package mod.hilal.saif.activities.tools;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceDialogFragmentCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * A {@link ListPreference} dialog that uses the app's Material 3 alert dialog theme instead of
 * the plain AppCompat dialog used by the default preference implementation.
 */
public class MaterialListPreferenceDialogFragment extends PreferenceDialogFragmentCompat {
    private static final String SAVE_STATE_INDEX = "MaterialListPreferenceDialogFragment.index";
    private static final String SAVE_STATE_ENTRIES = "MaterialListPreferenceDialogFragment.entries";
    private static final String SAVE_STATE_ENTRY_VALUES = "MaterialListPreferenceDialogFragment.entryValues";

    private int clickedEntryIndex = -1;
    private CharSequence[] entries;
    private CharSequence[] entryValues;

    public MaterialListPreferenceDialogFragment() {
    }

    @NonNull
    public static MaterialListPreferenceDialogFragment newInstance(@NonNull String key) {
        MaterialListPreferenceDialogFragment fragment = new MaterialListPreferenceDialogFragment();
        Bundle args = new Bundle(1);
        args.putString(ARG_KEY, key);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState == null) {
            ListPreference preference = getListPreference();
            if (preference.getEntries() == null || preference.getEntryValues() == null) {
                throw new IllegalStateException("ListPreference requires an entries array and an entryValues array.");
            }
            entries = preference.getEntries();
            entryValues = preference.getEntryValues();
            clickedEntryIndex = preference.findIndexOfValue(preference.getValue());
        } else {
            clickedEntryIndex = savedInstanceState.getInt(SAVE_STATE_INDEX, -1);
            entries = savedInstanceState.getCharSequenceArray(SAVE_STATE_ENTRIES);
            entryValues = savedInstanceState.getCharSequenceArray(SAVE_STATE_ENTRY_VALUES);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(SAVE_STATE_INDEX, clickedEntryIndex);
        outState.putCharSequenceArray(SAVE_STATE_ENTRIES, entries);
        outState.putCharSequenceArray(SAVE_STATE_ENTRY_VALUES, entryValues);
    }

    @NonNull
    private ListPreference getListPreference() {
        return (ListPreference) getPreference();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        ListPreference preference = getListPreference();
        CharSequence title = preference.getDialogTitle() != null
                ? preference.getDialogTitle()
                : preference.getTitle();
        CharSequence positiveText = preference.getPositiveButtonText() != null
                ? preference.getPositiveButtonText()
                : getText(android.R.string.ok);
        CharSequence negativeText = preference.getNegativeButtonText() != null
                ? preference.getNegativeButtonText()
                : getText(android.R.string.cancel);

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(title)
                .setSingleChoiceItems(entries, clickedEntryIndex, (dialog, which) -> clickedEntryIndex = which)
                .setPositiveButton(positiveText, this)
                .setNegativeButton(negativeText, this)
                .create();
    }

    @Override
    public void onDialogClosed(boolean positiveResult) {
        if (!positiveResult || clickedEntryIndex < 0 || entryValues == null) {
            return;
        }
        String value = entryValues[clickedEntryIndex].toString();
        ListPreference preference = getListPreference();
        if (preference.callChangeListener(value)) {
            preference.setValue(value);
        }
    }
}
