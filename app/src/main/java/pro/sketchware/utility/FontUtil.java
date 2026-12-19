package pro.sketchware.utility;

import java.io.File;
import java.util.ArrayList;
import java.util.Locale;

public class FontUtil {

    private static final String[] FONT_EXTENSIONS = {"ttf", "otf", "ttc"};

    public static ArrayList<String> listResFontNames(String sc_id) {
        ArrayList<String> names = new ArrayList<>();
        File fontDir = new File(new FilePathUtil().getPathResourceFont(sc_id));
        File[] files = fontDir.listFiles();
        if (files == null) {
            return names;
        }
        for (File file : files) {
            if (!file.isFile()) {
                continue;
            }
            String name = file.getName();
            int dot = name.lastIndexOf('.');
            if (dot <= 0) {
                continue;
            }
            String extension = name.substring(dot + 1).toLowerCase(Locale.ROOT);
            if (isFontExtension(extension)) {
                names.add(name.substring(0, dot));
            }
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public static boolean isFontExtension(String extension) {
        for (String fontExtension : FONT_EXTENSIONS) {
            if (fontExtension.equals(extension)) {
                return true;
            }
        }
        return false;
    }
}
