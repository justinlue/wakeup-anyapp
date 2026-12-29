package com.example.wakeupassistant;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class AndroidEventLog implements TimerEngine.EventLog {
    private static final String KEY = "events";
    final SharedPreferences preferences;

    AndroidEventLog(Context context) {
        preferences = context.getSharedPreferences("event_log", Context.MODE_PRIVATE);
    }

    @Override public List<Event> load() {
        List<Event> events = new ArrayList<>();
        JSONArray rows = new JSONArray();
        try {
            rows = new JSONArray(preferences.getString(KEY, "[]"));
        } catch (JSONException invalid) {
            // A damaged log must never prevent a Wake.
        }
        for (int i = 0; i < rows.length(); i++) {
            try {
                JSONObject row = rows.getJSONObject(i);
                events.add(new Event(Event.Kind.valueOf(row.getString("kind")),
                        row.getString("package"), row.getLong("at"), row.optLong("late")));
            } catch (JSONException | IllegalArgumentException invalid) {
                // Keep the readable entries even if an event kind has changed.
            }
        }
        return events;
    }

    @Override public void save(List<Event> events) {
        JSONArray rows = new JSONArray();
        try {
            for (Event event : events) {
                rows.put(new JSONObject().put("kind", event.kind.name())
                        .put("package", event.packageName).put("at", event.atMillis)
                        .put("late", event.lateMillis));
            }
        } catch (JSONException invalid) {
            return;
        }
        preferences.edit().putString(KEY, rows.toString()).apply();
    }
}
