package cz.postpepek.mojepapirky;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class NoteStore {
    private static final String PREFS_NAME = "moje_papirky";
    private static final String KEY_NOTES = "notes";
    private static final String KEY_DEFAULT_COLOR = "default_color";
    private static final String KEY_DEFAULT_FONT = "default_font";
    private static final String KEY_DEFAULT_SIZE = "default_size";
    private static final String KEY_DEFAULT_BOLD = "default_bold";
    private static final String KEY_DEFAULT_ALIGNMENT = "default_alignment";

    private final SharedPreferences preferences;

    NoteStore(Context context) {
        preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    List<Note> loadNotes() {
        List<Note> notes = new ArrayList<>();
        String stored = preferences.getString(KEY_NOTES, "[]");
        try {
            JSONArray array = new JSONArray(stored);
            for (int i = 0; i < array.length(); i++) {
                notes.add(Note.fromJson(array.getJSONObject(i)));
            }
        } catch (JSONException ignored) {
            notes.clear();
        }
        return notes;
    }

    void saveNotes(List<Note> notes) {
        JSONArray array = new JSONArray();
        for (Note note : notes) {
            try {
                array.put(note.toJson());
            } catch (JSONException ignored) {
            }
        }
        preferences.edit().putString(KEY_NOTES, array.toString()).apply();
    }

    Note createNote() {
        long now = System.currentTimeMillis();
        Note note = new Note();
        note.id = now;
        note.createdAt = now;
        note.updatedAt = now;
        note.title = "";
        note.body = "";
        note.label = Note.LABEL_NONE;
        note.color = getDefaultColor();
        note.fontSize = getDefaultFontSize();
        note.cardSize = getDefaultCardSize();
        note.alignment = getDefaultAlignment();
        note.bold = getDefaultBold();
        note.pinned = false;
        return note;
    }

    int getDefaultColor() {
        return preferences.getInt(KEY_DEFAULT_COLOR, 0xFFFFE88A);
    }

    int getDefaultFontSize() {
        return preferences.getInt(KEY_DEFAULT_FONT, 18);
    }

    int getDefaultCardSize() {
        return preferences.getInt(KEY_DEFAULT_SIZE, 1);
    }

    boolean getDefaultBold() {
        return preferences.getBoolean(KEY_DEFAULT_BOLD, false);
    }

    int getDefaultAlignment() {
        return preferences.getInt(KEY_DEFAULT_ALIGNMENT, 0);
    }

    void saveDefaults(int color, int fontSize, int cardSize, boolean bold, int alignment) {
        preferences.edit()
                .putInt(KEY_DEFAULT_COLOR, color)
                .putInt(KEY_DEFAULT_FONT, fontSize)
                .putInt(KEY_DEFAULT_SIZE, cardSize)
                .putBoolean(KEY_DEFAULT_BOLD, bold)
                .putInt(KEY_DEFAULT_ALIGNMENT, alignment)
                .apply();
    }
}

