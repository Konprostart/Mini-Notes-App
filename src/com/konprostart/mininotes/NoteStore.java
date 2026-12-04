package com.konprostart.mininotes;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Local, offline storage for notes.
 * Notes are kept in a JSON array inside app-private SharedPreferences, so they
 * survive app restarts and are never sent anywhere.
 */
public final class NoteStore {

    private static final String PREFS = "mini_notes";
    private static final String KEY_NOTES = "notes";

    private final SharedPreferences prefs;

    public NoteStore(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** All notes, newest first. */
    public List<Note> loadAll() {
        List<Note> notes = new ArrayList<>();
        String raw = prefs.getString(KEY_NOTES, null);
        if (raw == null || raw.isEmpty()) {
            return notes;
        }
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.getJSONObject(i);
                notes.add(new Note(
                        object.optLong("id"),
                        object.optString("title", ""),
                        object.optString("body", ""),
                        object.optLong("createdAt")));
            }
        } catch (JSONException ignored) {
            // Corrupt payload: start clean rather than crash on launch.
            return new ArrayList<>();
        }
        Collections.sort(notes, new Comparator<Note>() {
            @Override
            public int compare(Note a, Note b) {
                return Long.compare(b.getCreatedAt(), a.getCreatedAt());
            }
        });
        return notes;
    }

    /** Adds a note and returns the list in its new state. */
    public List<Note> add(String title, String body) {
        List<Note> notes = loadAll();
        long now = System.currentTimeMillis();
        notes.add(0, new Note(now, title, body, now));
        save(notes);
        return notes;
    }

    /** Removes a note by id and returns the list in its new state. */
    public List<Note> remove(long id) {
        List<Note> notes = loadAll();
        for (int i = 0; i < notes.size(); i++) {
            if (notes.get(i).getId() == id) {
                notes.remove(i);
                break;
            }
        }
        save(notes);
        return notes;
    }

    private void save(List<Note> notes) {
        JSONArray array = new JSONArray();
        try {
            for (Note note : notes) {
                JSONObject object = new JSONObject();
                object.put("id", note.getId());
                object.put("title", note.getTitle());
                object.put("body", note.getBody());
                object.put("createdAt", note.getCreatedAt());
                array.put(object);
            }
        } catch (JSONException ignored) {
            return;
        }
        prefs.edit().putString(KEY_NOTES, array.toString()).apply();
    }
}
