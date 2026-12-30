package mod.hey.studios.code;

import static pro.sketchware.utility.GsonUtils.getGson;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Pair;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.ColorUtils;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;

import a.a.a.Lx;
import io.github.rosemoe.sora.langs.java.JavaLanguage;
import io.github.rosemoe.sora.langs.textmate.TextMateColorScheme;
import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.widget.component.EditorAutoCompletion;
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme;
import io.github.rosemoe.sora.widget.schemes.SchemeDarcula;
import io.github.rosemoe.sora.widget.schemes.SchemeEclipse;
import io.github.rosemoe.sora.widget.schemes.SchemeGitHub;
import io.github.rosemoe.sora.widget.schemes.SchemeNotepadXX;
import io.github.rosemoe.sora.widget.schemes.SchemeVS2019;
import mod.hey.studios.util.Helper;
import mod.jbk.code.CodeEditorColorSchemes;
import mod.jbk.code.CodeEditorLanguages;
import pro.sketchware.R;
import pro.sketchware.activities.preview.LayoutPreviewActivity;
import pro.sketchware.databinding.CodeEditorHsBinding;
import pro.sketchware.utility.EditorUtils;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.SketchwareUtil;
import pro.sketchware.utility.ThemeUtils;
import pro.sketchware.utility.UI;

public class SrcCodeEditor extends BaseAppCompatActivity {
    public static final String FLAG_FROM_ANDROID_MANIFEST = "from_android_manifest";
    public static final List<Pair<String, Class<? extends EditorColorScheme>>> KNOWN_COLOR_SCHEMES = List.of(
            new Pair<>("Default", EditorColorScheme.class),
            new Pair<>("Darcula", SchemeDarcula.class),
            new Pair<>("GitHub", SchemeGitHub.class),
            new Pair<>("Eclipse", SchemeEclipse.class),
            new Pair<>("VS2019", SchemeVS2019.class),
            new Pair<>("NotepadXX", SchemeNotepadXX.class)
    );
    /**
     * Factories for the built-in schemes declared in {@link #KNOWN_COLOR_SCHEMES},
     * keyed by the scheme class. Fresh instances are created on demand: a color
     * scheme can only be attached to one editor, and the keying keeps the factory
     * in sync with the dialog order without reflection.
     */
    private static final Map<Class<?>, Supplier<EditorColorScheme>> SCHEME_FACTORIES = Map.of(
            EditorColorScheme.class, EditorColorScheme::new,
            SchemeDarcula.class, SchemeDarcula::new,
            SchemeGitHub.class, SchemeGitHub::new,
            SchemeEclipse.class, SchemeEclipse::new,
            SchemeVS2019.class, SchemeVS2019::new,
            SchemeNotepadXX.class, SchemeNotepadXX::new
    );
    /**
     * Display names of the available TextMate themes, in the same order as
     * {@link mod.jbk.code.CodeEditorColorSchemes#THEMES}.
     */
    public static final List<String> KNOWN_TEXTMATE_THEMES = List.of(
            "Default", "Darcula", "GitHub", "Eclipse", "Xcode",
            "Solarized Light", "Monokai", "One Dark"
    );
    public static SharedPreferences pref;
    public static int languageId;
    private String beforeContent = "";
    private CodeEditorHsBinding binding;
    private boolean fromAndroidManifest;
    private String scId;
    private String activityName;

    public static void loadCESettings(Context c, CodeEditor ed, String prefix) {
        loadCESettings(c, ed, prefix, false);
    }

    public static void loadCESettings(Context c, CodeEditor ed, String prefix, boolean loadTheme) {
        pref = c.getSharedPreferences("hsce", Activity.MODE_PRIVATE);

        int text_size = pref.getInt(prefix + "_ts", 12);
        int theme = pref.getInt(prefix + "_theme", 1);
        boolean word_wrap = pref.getBoolean(prefix + "_ww", false);
        boolean auto_c = pref.getBoolean(prefix + "_ac", true);
        boolean auto_complete_symbol_pairs = pref.getBoolean(prefix + "_acsp", true);

        if (loadTheme) selectTheme(ed, theme);
        ed.setTextSize(text_size);
        ed.setWordwrap(word_wrap);
        ed.getProps().symbolPairAutoCompletion = auto_complete_symbol_pairs;
        ed.getComponent(EditorAutoCompletion.class).setEnabled(auto_c);
    }

    public static void selectTheme(CodeEditor ed, int which) {
        // Built-in schemes only recolor the editor chrome; use selectTextMateTheme for Kotlin/XML.
        // The factory map is keyed by the classes declared in KNOWN_COLOR_SCHEMES, so the
        // dialog order and the applied scheme stay in sync; a fresh instance is required
        // because a scheme can only be attached to one editor.
        Class<? extends EditorColorScheme> cls = (which >= 0 && which < KNOWN_COLOR_SCHEMES.size())
                ? KNOWN_COLOR_SCHEMES.get(which).second
                : EditorColorScheme.class;
        Supplier<EditorColorScheme> factory = SCHEME_FACTORIES.get(cls);
        ed.setColorScheme(factory != null ? factory.get() : new EditorColorScheme());
    }

    /**
     * Applies one of the TextMate themes ({@link #KNOWN_TEXTMATE_THEMES}).
     */
    public static void selectTextMateTheme(CodeEditor ed, int which) {
        String theme = CodeEditorColorSchemes.THEMES[which];
        ed.setColorScheme(CodeEditorColorSchemes.loadTextMateColorScheme(theme));
    }

    /**
     * Default TextMate theme: Darcula in dark mode, GitHub in light mode.
     */
    public static int defaultTextMateTheme(Context c) {
        return ThemeUtils.isDarkThemeEnabled(c)
                ? CodeEditorColorSchemes.themeIndex(CodeEditorColorSchemes.THEME_DRACULA)
                : CodeEditorColorSchemes.themeIndex(CodeEditorColorSchemes.THEME_GITHUB);
    }

    /**
     * One-time migration for the {@link #KNOWN_COLOR_SCHEMES} reordering, which moved
     * "Darcula" from index 3 to index 1.
     * Old order: Default(0) GitHub(1) Eclipse(2) Darcula(3) VS2019(4) NotepadXX(5).
     * New order: Default(0) Darcula(1) GitHub(2) Eclipse(3) VS2019(4) NotepadXX(5).
     * Preserves the theme the user was last seeing; the flag makes it run once.
     */
    private static void migrateThemePref(SharedPreferences sp) {
        if (sp.getBoolean("act_theme_migrated", false) || !sp.contains("act_theme")) return;
        int old = sp.getInt("act_theme", 1);
        int remapped = switch (old) {
            case 1 -> 2; // GitHub
            case 2 -> 3; // Eclipse
            case 3 -> 1; // Darcula
            default -> old;
        };
        sp.edit().putInt("act_theme", remapped).putBoolean("act_theme_migrated", true).apply();
    }

    public static void selectLanguage(CodeEditor ed, int which) {
        switch (which) {
            default:
            case 0:
                ed.setEditorLanguage(new JavaLanguage());
                languageId = 0;
                break;

            case 1:
                ed.setEditorLanguage(CodeEditorLanguages.loadTextMateLanguage(CodeEditorLanguages.SCOPE_NAME_KOTLIN));
                languageId = 1;
                break;

            case 2:
                ed.setEditorLanguage(CodeEditorLanguages.loadTextMateLanguage(CodeEditorLanguages.SCOPE_NAME_XML));
                languageId = 2;
                break;
        }

    }

    public static String prettifyXml(String xml, int indentAmount, Intent extras) {
        if (xml == null || xml.trim().isEmpty()) return xml;

        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(new InputSource(
                    new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))));
            document.normalize();

            XPath xPath = XPathFactory.newInstance().newXPath();
            NodeList nodeList = (NodeList) xPath.evaluate(
                    "//text()[normalize-space()='']", document, XPathConstants.NODESET);
            for (int i = 0; i < nodeList.getLength(); ++i) {
                Node node = nodeList.item(i);
                node.getParentNode().removeChild(node);
            }

            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount",
                    String.valueOf(indentAmount));

            boolean omitXmlDecl = extras != null && extras.hasExtra("disableHeader");
            if (omitXmlDecl) {
                transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
            }

            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(document), new StreamResult(writer));
            String result = writer.toString();

            if (!omitXmlDecl && result.startsWith("<?xml")) {
                int endOfDecl = result.indexOf("?>");
                if (endOfDecl != -1 && endOfDecl + 2 < result.length()
                        && result.charAt(endOfDecl + 2) != '\n') {
                    result = result.substring(0, endOfDecl + 2) + "\n"
                            + result.substring(endOfDecl + 2);
                }
            }

            String[] lines = result.split("\n");
            StringBuilder formatted = new StringBuilder();
            for (String line : lines) {
                String trimmed = line.trim();

                if (trimmed.startsWith("<") && !trimmed.startsWith("<?")
                        && !trimmed.startsWith("<!") && trimmed.contains(" ")
                        && !trimmed.startsWith("</")) {

                    int indentBase = line.indexOf('<');
                    String baseIndent = " ".repeat(Math.max(0, indentBase));
                    String attrIndent = baseIndent + "    "; // 4-space attribute indent

                    boolean selfClosing = trimmed.endsWith("/>");
                    int tagEnd = trimmed.indexOf(' ');

                    if (tagEnd > 0) {
                        String tagName = trimmed.substring(1, tagEnd);
                        String attrPart = trimmed.substring(tagEnd + 1)
                                .replaceAll("/?>$", "").trim();
                        String[] attrs = attrPart.split("\\s+(?=[^=]+\\=)");

                        formatted.append(baseIndent).append("<").append(tagName).append("\n");
                        for (String attr : attrs) {
                            formatted.append(attrIndent).append(attr.trim()).append("\n");
                        }

                        int lastNewline = formatted.lastIndexOf("\n");
                        if (lastNewline != -1) {
                            formatted.delete(lastNewline, formatted.length());
                        }

                        formatted.append(selfClosing ? " />" : ">").append("\n");
                    } else {
                        formatted.append(line).append("\n");
                    }
                } else {
                    formatted.append(line).append("\n");
                }
            }

            return formatted.toString().trim();

        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Adds a specified amount of tabs.
     */
    public static void a(StringBuilder code, int tabAmount) {
        for (int i = 0; i < tabAmount; ++i) {
            code.append('\t');
        }
    }

    public static void showSwitchThemeDialog(Activity activity, CodeEditor codeEditor, DialogInterface.OnClickListener listener) {
        EditorColorScheme currentScheme = codeEditor.getColorScheme();
        int selectedThemeIndex = -1;
        for (int i = 0; i < KNOWN_COLOR_SCHEMES.size(); i++) {
            if (KNOWN_COLOR_SCHEMES.get(i).second.equals(currentScheme.getClass())) {
                selectedThemeIndex = i;
                break;
            }
        }
        String[] themeItems = KNOWN_COLOR_SCHEMES.stream()
                .map(pair -> pair.first)
                .toArray(String[]::new);
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.common_word_select_theme)
                .setSingleChoiceItems(themeItems, selectedThemeIndex, listener)
                .setNegativeButton(R.string.common_word_cancel, null)
                .show();
    }

    public static void showSwitchTextMateThemeDialog(Activity activity, CodeEditor codeEditor, DialogInterface.OnClickListener listener) {
        int selected;
        if (codeEditor.getColorScheme() instanceof TextMateColorScheme) {
            selected = (pref != null && pref.contains("act_tmtheme"))
                    ? pref.getInt("act_tmtheme", 0)
                    : defaultTextMateTheme(activity);
        } else {
            selected = 0;
        }
        String[] items = KNOWN_TEXTMATE_THEMES.toArray(new String[0]);
        new MaterialAlertDialogBuilder(activity)
                .setTitle(Helper.getResString(R.string.common_word_select_theme))
                .setSingleChoiceItems(items, selected, listener)
                .setNegativeButton(R.string.common_word_cancel, null)
                .show();
    }

    public static void showSwitchLanguageDialog(Activity activity, CodeEditor codeEditor, DialogInterface.OnClickListener listener) {
        CharSequence[] languagesList = {
                "Java",
                "Kotlin",
                "XML"
        };

        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.common_word_select_language)
                .setSingleChoiceItems(languagesList, languageId, listener)
                .setNegativeButton(R.string.common_word_cancel, null)
                .show();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);

        binding = CodeEditorHsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        fromAndroidManifest = getIntent().getBooleanExtra(FLAG_FROM_ANDROID_MANIFEST, false);
        String title = getIntent().getStringExtra("title");
        scId = getIntent().getStringExtra("sc_id");
        activityName = getIntent().getStringExtra("activity_name");

        binding.editor.setTypefaceText(EditorUtils.getTypeface(this));
        binding.editor.setTextSize(16);

        if (fromAndroidManifest) {
            String filePath = FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId + "/Injection/androidmanifest/activities_components.json";
            if (FileUtil.isExistFile(filePath)) {
                ArrayList<HashMap<String, Object>> arrayList = getGson()
                        .fromJson(FileUtil.readFile(filePath), Helper.TYPE_MAP_LIST);
                if (arrayList != null) {
                    for (int i = 0; i < arrayList.size(); i++) {
                        if (arrayList.get(i).get("name").equals(activityName)) {
                            beforeContent = (String) arrayList.get(i).get("value");
                        }
                    }
                }
            }
        }

        if (!fromAndroidManifest)
            beforeContent = FileUtil.readFile(getIntent().getStringExtra("content"));
        binding.editor.setText(beforeContent);

        boolean textMateLanguage = false;
        if (title.endsWith(".java")) {
            binding.editor.setEditorLanguage(new JavaLanguage());
            languageId = 0;
        } else if (title.endsWith(".kt")) {
            binding.editor.setEditorLanguage(CodeEditorLanguages.loadTextMateLanguage(CodeEditorLanguages.SCOPE_NAME_KOTLIN));
            languageId = 1;
            textMateLanguage = true;
        } else if (title.endsWith(".xml")) {
            binding.editor.setEditorLanguage(CodeEditorLanguages.loadTextMateLanguage(CodeEditorLanguages.SCOPE_NAME_XML));
            languageId = 2;
            textMateLanguage = true;
        }

        // Apply the theme matching the active language: a saved TextMate theme
        // for Kotlin/XML (auto default on first open, matching the app's light/dark
        // polarity), else the built-in scheme.
        SharedPreferences hsce = getSharedPreferences("hsce", Activity.MODE_PRIVATE);
        migrateThemePref(hsce);
        loadCESettings(this, binding.editor, "act");
        if (textMateLanguage) {
            int tmDefault = defaultTextMateTheme(getApplicationContext());
            int tmTheme = hsce.contains("act_tmtheme") ? hsce.getInt("act_tmtheme", 0) : tmDefault;
            applyEditorTheme(true, tmTheme);
        } else {
            applyEditorTheme(false, hsce.getInt("act_theme", 1));
        }
        loadToolbar();

        UI.addSystemWindowInsetToPadding(binding.appBarLayout, true, true, true, false);
        // This activity is edge-to-edge, so its window is not resized when the soft keyboard
        // appears. Apply the IME inset to the editor's bottom margin so the editor shrinks
        // above the keyboard; otherwise Sora's auto-completion popup, which is clamped to
        // the editor's bounds, would render over the keyboard (the ASd editor dialog avoids
        // this because its window resizes with the keyboard).
        UI.addSystemWindowInsetToMargin(binding.editor, true, false, true, true, true);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                String baseline = beforeContent != null ? beforeContent : "";
                if (baseline.equals(binding.editor.getText().toString())) {
                    finish();
                } else {
                    MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(SrcCodeEditor.this);
                    dialog.setIcon(R.drawable.ic_warning_96dp);
                    dialog.setTitle(R.string.common_word_warning);
                    dialog.setMessage(R.string.src_code_editor_unsaved_changes_dialog_warning_message);

                    dialog.setPositiveButton(R.string.common_word_exit, (v, which) -> {
                        v.dismiss();
                        finish();
                    });
                    dialog.setNegativeButton(R.string.common_word_cancel, null);
                    dialog.show();
                }
            }
        });
    }

    public void save() {
        beforeContent = binding.editor.getText().toString();

        if (fromAndroidManifest) {
            String filePath = FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId + "/Injection/androidmanifest/activities_components.json";
            if (FileUtil.isExistFile(filePath)) {
                ArrayList<HashMap<String, Object>> activitiesComponents = getGson()
                        .fromJson(FileUtil.readFile(filePath), Helper.TYPE_MAP_LIST);
                if (activitiesComponents == null) {
                    activitiesComponents = new ArrayList<>();
                }
                for (int i = 0; i < activitiesComponents.size(); i++) {
                    if (activitiesComponents.get(i).get("name").equals(activityName)) {
                        activitiesComponents.get(i).put("value", beforeContent);
                        FileUtil.writeFile(filePath, getGson().toJson(activitiesComponents));
                        SketchwareUtil.toast(Helper.getResString(R.string.common_word_saved));
                        return;
                    }
                }
                HashMap<String, Object> map = new HashMap<>();
                map.put("name", activityName);
                map.put("value", beforeContent);
                activitiesComponents.add(map);
                FileUtil.writeFile(filePath, getGson().toJson(activitiesComponents));
            } else {
                ArrayList<HashMap<String, Object>> arrayList = new ArrayList<>();
                HashMap<String, Object> map = new HashMap<>();
                map.put("name", activityName);
                map.put("value", beforeContent);
                arrayList.add(map);
                FileUtil.writeFile(filePath, getGson().toJson(arrayList));
            }
        } else FileUtil.writeFile(getIntent().getStringExtra("content"), beforeContent);

        SketchwareUtil.toast(Helper.getResString(R.string.common_word_saved));
    }

    private void loadToolbar() {
        {
            String title = getIntent().getStringExtra("title");
            binding.toolbar.setTitle(title);
            SharedPreferences local_pref = getSharedPreferences("hsce", Activity.MODE_PRIVATE);
            Menu toolbarMenu = binding.toolbar.getMenu();
            toolbarMenu.clear();
            toolbarMenu.add(Menu.NONE, 1, Menu.NONE, R.string.common_word_undo).setIcon(AppCompatResources.getDrawable(this, R.drawable.ic_mtrl_undo)).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            toolbarMenu.add(Menu.NONE, 2, Menu.NONE, R.string.common_word_redo).setIcon(AppCompatResources.getDrawable(this, R.drawable.ic_mtrl_redo)).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            toolbarMenu.add(Menu.NONE, 3, Menu.NONE, R.string.common_word_save).setIcon(AppCompatResources.getDrawable(this, R.drawable.ic_mtrl_save)).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            if (isFileInLayoutFolder() && getIntent().hasExtra("sc_id")) {
                toolbarMenu.add(Menu.NONE, 4, Menu.NONE, R.string.common_word_layout_preview);
            }
            toolbarMenu.add(Menu.NONE, 5, Menu.NONE, R.string.msg_find_amp_replace);
            toolbarMenu.add(Menu.NONE, 6, Menu.NONE, R.string.common_word_word_wrap).setCheckable(true).setChecked(local_pref.getBoolean("act_ww", false));
            toolbarMenu.add(Menu.NONE, 7, Menu.NONE, R.string.common_word_pretty_print);
            toolbarMenu.add(Menu.NONE, 8, Menu.NONE, R.string.code_editor_select_language);
            toolbarMenu.add(Menu.NONE, 9, Menu.NONE, R.string.code_editor_select_theme);
            toolbarMenu.add(Menu.NONE, 10, Menu.NONE, R.string.common_word_auto_complete).setCheckable(true).setChecked(local_pref.getBoolean("act_ac", true));
            toolbarMenu.add(Menu.NONE, 11, Menu.NONE, R.string.msg_auto_complete_symbol_pair).setCheckable(true).setChecked(local_pref.getBoolean("act_acsp", true));

            binding.toolbar.setOnMenuItemClickListener(item -> {
                switch (item.getItemId()) {
                    case 1: // Undo
                        binding.editor.undo();
                        break;

                    case 2: // Redo
                        binding.editor.redo();
                        break;

                    case 3: // Save
                        save();
                        break;

                    case 7: // Pretty print
                        if (getIntent().hasExtra("java")) {
                            StringBuilder b = new StringBuilder();

                            for (String line : binding.editor.getText().toString().split("\n")) {
                                String trims = (line + "X").trim();
                                trims = trims.substring(0, trims.length() - 1);

                                b.append(trims);
                                b.append("\n");
                            }

                            boolean err = false;
                            String ss = b.toString();

                            try {
                                ss = Lx.j(ss, true);
                            } catch (Exception e) {
                                err = true;
                                SketchwareUtil.toastError(Helper.getResString(R.string.code_editor_incorrectly_nested_parentheses));
                            }

                            if (!err) binding.editor.setText(ss);

                        } else if (getIntent().hasExtra("xml")) {
                            String format = prettifyXml(binding.editor.getText().toString(), 4, getIntent());

                            if (format != null) {
                                binding.editor.setText(format);
                            } else {
                                SketchwareUtil.toastError(Helper.getResString(R.string.code_editor_failed_to_format_xml), Toast.LENGTH_LONG);
                            }
                        } else {
                            SketchwareUtil.toast(Helper.getResString(R.string.code_editor_only_java_xml_formattable));
                        }
                        break;

                    case 8: // Select language
                        showSwitchLanguageDialog(this, binding.editor, (dialog, which) -> {
                            selectLanguage(binding.editor, which);
                            // Re-sync the color scheme to match the new language.
                            if (which == 0) {
                                applyEditorTheme(false, pref.getInt("act_theme", 1));
                            } else {
                                int tmDefault = defaultTextMateTheme(getApplicationContext());
                                int tmTheme = pref.contains("act_tmtheme") ? pref.getInt("act_tmtheme", 0) : tmDefault;
                                applyEditorTheme(true, tmTheme);
                            }
                            dialog.dismiss();
                        });
                        break;

                    case 5: // Find & Replace
                        binding.editor.getSearcher().stopSearch();
                        binding.editor.beginSearchMode();
                        binding.editor.postDelayed(() -> {
                            View decor = getWindow().getDecorView();
                            View searchSrcText = null;
                            int resId = getResources().getIdentifier("search_src_text", "id", "android");
                            if (resId != 0) {
                                searchSrcText = decor.findViewById(resId);
                            }
                            if (searchSrcText == null) {
                                int appcompatResId = androidx.appcompat.R.id.search_src_text;
                                searchSrcText = decor.findViewById(appcompatResId);
                            }
                            if (searchSrcText != null) {
                                searchSrcText.setFocusableInTouchMode(true);
                                searchSrcText.requestFocus();
                                android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                                if (imm != null) {
                                    imm.showSoftInput(searchSrcText, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
                                }
                            }
                        }, 250);
                        break;

                    case 9: // Select theme
                        if (binding.editor.getColorScheme() instanceof TextMateColorScheme) {
                            showSwitchTextMateThemeDialog(this, binding.editor, (dialog, which) -> {
                                applyEditorTheme(true, which);
                                pref.edit().putInt("act_tmtheme", which).apply();
                                dialog.dismiss();
                            });
                        } else {
                            showSwitchThemeDialog(this, binding.editor, (dialog, which) -> {
                                applyEditorTheme(false, which);
                                pref.edit().putInt("act_theme", which).apply();
                                dialog.dismiss();
                            });
                        }
                        break;

                    case 6: // Word wrap
                        item.setChecked(!item.isChecked());
                        binding.editor.setWordwrap(item.isChecked());

                        pref.edit().putBoolean("act_ww", item.isChecked()).apply();
                        break;

                    case 11: // Auto complete symbol pair
                        item.setChecked(!item.isChecked());
                        binding.editor.getProps().symbolPairAutoCompletion = item.isChecked();

                        pref.edit().putBoolean("act_acsp", item.isChecked()).apply();
                        break;

                    case 10: // Auto complete
                        item.setChecked(!item.isChecked());

                        binding.editor.getComponent(EditorAutoCompletion.class).setEnabled(item.isChecked());
                        pref.edit().putBoolean("act_ac", item.isChecked()).apply();
                        break;

                    case 4: // Layout Preview
                        toLayoutPreview();
                        break;

                    default:
                        return false;
                }
                return true;
            });
        }
    }

    @Override
    public void onStop() {
        super.onStop();

        float scaledDensity = getResources().getDisplayMetrics().scaledDensity;
        pref.edit().putInt("act_ts", (int) (binding.editor.getTextSizePx() / scaledDensity)).apply();
    }

    private boolean isFileInLayoutFolder() {
        String content = getIntent().getStringExtra("content");
        if (content != null) {
            File file = new File(content);
            if (content.contains("/resource/layout/")) {
                String layoutFolder = file.getParent();
                return layoutFolder != null && layoutFolder.endsWith("/resource/layout");
            }
        }
        return false;
    }

    private void toLayoutPreview() {
        Intent intent = new Intent(getApplicationContext(), LayoutPreviewActivity.class);
        intent.putExtras(getIntent());
        intent.putExtra("xml", binding.editor.getText().toString());
        startActivity(intent);
    }

    /**
     * Applies a theme to the editor and recolors the editor region to match it.
     * Sora only draws the scheme's background inside the editor's canvas; without this,
     * the surrounding region (root view and the top/bottom inset margins around the editor,
     * including the gap above the keyboard) keeps the app theme's color. So whenever the
     * picked theme's light/dark polarity differs from the app theme's, the background and
     * text look only half-changed.
     */
    private void applyEditorTheme(boolean textMate, int which) {
        if (textMate) selectTextMateTheme(binding.editor, which);
        else selectTheme(binding.editor, which);

        EditorColorScheme scheme = binding.editor.getColorScheme();
        int bg = scheme.getColor(EditorColorScheme.WHOLE_BACKGROUND);
        binding.getRoot().setBackgroundColor(bg);
        binding.editor.setBackgroundColor(bg);

        // The TextMate path of Sora does not set the line number colors; the default
        // gray (0xFF505050) is unreadable on dark backgrounds.
        if (textMate) {
            scheme.setColor(EditorColorScheme.LINE_NUMBER,
                    ColorUtils.calculateLuminance(bg) < 0.5f ? 0xFF8A8A8A : 0xFF616161);
        }
    }
}