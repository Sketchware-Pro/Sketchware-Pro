package pro.sketchware.core.ai;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import pro.sketchware.utility.FileUtil;

public class AiChatRepository {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<AiChatMessage>>() {}.getType();

    private final File storageDir;

    public AiChatRepository(Context context) {
        this.storageDir = new File(context.getApplicationContext().getFilesDir(), "ai_chat_history");
        if (!this.storageDir.exists()) {
            this.storageDir.mkdirs();
        }
    }

    public List<AiChatMessage> loadMessages(String scId) {
        File file = getHistoryFile(scId);
        if (!file.exists()) {
            return new ArrayList<>();
        }
        try {
            String json = FileUtil.readFile(file.getAbsolutePath());
            List<AiChatMessage> list = GSON.fromJson(json, LIST_TYPE);
            return list != null ? new ArrayList<>(list) : new ArrayList<>();
        } catch (Exception ignored) {
            return new ArrayList<>();
        }
    }

    public void saveMessages(String scId, List<AiChatMessage> messages) {
        File file = getHistoryFile(scId);
        try {
            FileUtil.writeFile(file.getAbsolutePath(), GSON.toJson(messages));
        } catch (Exception ignored) {
        }
    }

    public void clearMessages(String scId) {
        File file = getHistoryFile(scId);
        if (file.exists()) {
            file.delete();
        }
    }

    private File getHistoryFile(String scId) {
        String safeId = scId == null ? "default" : scId.replaceAll("[^a-zA-Z0-9._-]", "_");
        return new File(storageDir, safeId + ".json");
    }
}
