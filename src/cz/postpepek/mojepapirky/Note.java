package cz.postpepek.mojepapirky;

import org.json.JSONException;
import org.json.JSONObject;

final class Note {
    static final String LABEL_NONE = "Bez značky";
    static final String LABEL_IMPORTANT = "Důležité";
    static final String LABEL_MEETING = "Schůzka";
    static final String LABEL_TASK = "Úkol";
    static final String LABEL_CLIP = "Spona";
    static final String LABEL_IDEA = "Nápad";

    long id;
    long createdAt;
    long updatedAt;
    String title;
    String body;
    String label;
    int color;
    int fontSize;
    int cardSize;
    int alignment;
    boolean pinned;
    boolean bold;

    JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", id);
        object.put("createdAt", createdAt);
        object.put("updatedAt", updatedAt);
        object.put("title", title);
        object.put("body", body);
        object.put("label", label);
        object.put("color", color);
        object.put("fontSize", fontSize);
        object.put("cardSize", cardSize);
        object.put("alignment", alignment);
        object.put("pinned", pinned);
        object.put("bold", bold);
        return object;
    }

    static Note fromJson(JSONObject object) {
        Note note = new Note();
        long now = System.currentTimeMillis();
        note.id = object.optLong("id", now);
        note.createdAt = object.optLong("createdAt", now);
        note.updatedAt = object.optLong("updatedAt", now);
        note.title = object.optString("title", "");
        note.body = object.optString("body", "");
        note.label = object.optString("label", LABEL_NONE);
        note.color = object.optInt("color", 0xFFFFE88A);
        note.fontSize = Math.max(12, Math.min(36, object.optInt("fontSize", 18)));
        note.cardSize = Math.max(0, Math.min(3, object.optInt("cardSize", 1)));
        note.alignment = Math.max(0, Math.min(2, object.optInt("alignment", 0)));
        note.pinned = object.optBoolean("pinned", false);
        note.bold = object.optBoolean("bold", false);
        return note;
    }
}

