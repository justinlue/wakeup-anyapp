package com.example.wakeupassistant;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class CountdownStorage implements TimerEngine.Storage {
    private static final String KEY = "countdowns";
    private final SharedPreferences preferences;

    CountdownStorage(SharedPreferences preferences) {
        this.preferences = preferences;
    }

    @Override public List<Countdown> load() {
        List<Countdown> timers = new ArrayList<>();
        try {
            JSONArray rows = new JSONArray(preferences.getString(KEY, "[]"));
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                timers.add(new Countdown(row.getString("id"), row.getString("package"),
                        row.getLong("duration"), row.getLong("end"), row.getLong("elapsedEnd"),
                        row.getInt("boot"), row.getBoolean("on")));
            }
            return timers;
        } catch (JSONException e) {
            throw new IllegalStateException("Invalid Countdown storage", e);
        }
    }

    @Override public void save(List<Countdown> timers) {
        JSONArray rows = new JSONArray();
        try {
            for (Countdown timer : timers) {
                rows.put(new JSONObject().put("id", timer.id).put("package", timer.packageName)
                        .put("duration", timer.durationMillis).put("end", timer.endMillis)
                        .put("elapsedEnd", timer.endElapsedMillis).put("boot", timer.boot)
                        .put("on", timer.on));
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        preferences.edit().putString(KEY, rows.toString()).apply();
    }
}
