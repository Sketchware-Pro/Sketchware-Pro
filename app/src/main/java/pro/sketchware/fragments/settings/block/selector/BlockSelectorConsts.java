package pro.sketchware.fragments.settings.block.selector;

import android.os.Environment;

import java.io.File;

import mod.hey.studios.util.Helper;
import pro.sketchware.R;

public class BlockSelectorConsts {
    public static final File BLOCK_SELECTORS_FILE = new File(Environment.getExternalStorageDirectory(), ".sketchware/resources/block/My Block/menu.json");
    public static final File EXPORT_FILE = new File(Environment.getExternalStorageDirectory(), "/.sketchware/resources/block/export/menu/All_Menus.json");
    public static final String TAG = "BlockSelectorManager";

    public static final String DEFAULT_TYPEVIEW_NAME = "typeview";
    public static final String DEFAULT_TYPEVIEW_TITLE = "Select typeview:";

    /**
     * Resolves the title to display without changing what is persisted.
     */
    public static String getDisplayTitle(String name, String title) {
        if (DEFAULT_TYPEVIEW_NAME.equals(name) && DEFAULT_TYPEVIEW_TITLE.equals(title)) {
            return Helper.getResString(R.string.block_selector_default_typeview_title);
        }
        return title;
    }

    /**
     * Keeps the built-in default title stable in storage.
     */
    public static String getStoredTitle(String name, String title, String originalTitle) {
        if (DEFAULT_TYPEVIEW_NAME.equals(name)
                && DEFAULT_TYPEVIEW_TITLE.equals(originalTitle)
                && Helper.getResString(R.string.block_selector_default_typeview_title).equals(title)) {
            return DEFAULT_TYPEVIEW_TITLE;
        }
        return title;
    }
}