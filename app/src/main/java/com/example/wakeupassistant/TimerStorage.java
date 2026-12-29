package com.example.wakeupassistant;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class TimerStorage implements TimerEngine.Storage {
    private static final String KEY = "countdowns";
    private static final String KEEP_ALIVE = "keep_alive";
    private final SharedPreferences preferences;

    TimerStorage(SharedPreferences preferences) {
        this.preferences = preferences;
    }

    @Override public boolean keepAliveEnabled() {
        return preferences.getBoolean(KEEP_ALIVE, true);
    }

    void setKeepAliveEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEEP_ALIVE, enabled).apply();
    }

    @Override public List<Timer> load() {
        List<Timer> timers = new ArrayList<>();
        try {
            JSONArray rows = new JSONArray(preferences.getString(KEY, "[]"));
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                Timer.Kind kind = Timer.Kind.valueOf(
                        row.optString("kind", Timer.Kind.COUNTDOWN.name()));
                int hour = row.optInt("hour");
                int minute = row.optInt("minute");
                double[] times = parseTimes(row.optJSONArray("times"));
                if (times == null) times = Timer.defaultTimes(kind, hour, minute);
                int slot = row.has("slot") ? row.optInt("slot", -1)
                        : (kind == Timer.Kind.COUNTDOWN ? -1 : hour * 60 + minute);
                timers.add(new Timer(row.getString("id"), row.getString("package"),
                        row.getLong("duration"), row.getLong("end"), row.getLong("elapsedEnd"),
                        row.getInt("boot"), row.getBoolean("on"), kind,
                        hour, minute, row.optInt("days"),
                        row.optString("label", ""), row.optBoolean("alert", false),
                        row.optInt("offset", Integer.MIN_VALUE),
                        row.optLong("handledThroughLocal", Long.MIN_VALUE), times, slot));
            }
            return timers;
        } catch (JSONException e) {
            throw new IllegalStateException("Invalid Timer storage", e);
        }
    }

    private static double[] parseTimes(JSONArray array) throws JSONException {
        if (array == null) return null;
        double[] times = new double[Timer.SLOT_COUNT];
        Arrays.fill(times, Double.NaN);
        for (int i = 0; i < Math.min(array.length(), Timer.SLOT_COUNT); i++) {
            if (array.isNull(i)) continue;
            Object value = array.get(i);
            if (value instanceof Number) {
                double time = ((Number) value).doubleValue();
                if (!Double.isNaN(time)) times[i] = time;
            } else if ("NaN".equalsIgnoreCase(String.valueOf(value))) {
                times[i] = Double.NaN;
            }
        }
        return times;
    }

    @Override public void save(List<Timer> timers) {
        JSONArray rows = new JSONArray();
        try {
            for (Timer timer : timers) {
                JSONArray times = new JSONArray();
                for (double time : timer.times) {
                    times.put(Double.isNaN(time) ? "NaN" : (int) time);
                }
                rows.put(new JSONObject().put("id", timer.id).put("package", timer.packageName)
                        .put("duration", timer.durationMillis).put("end", timer.endMillis)
                        .put("elapsedEnd", timer.endElapsedMillis).put("boot", timer.boot)
                        .put("handledThroughLocal", timer.handledThroughLocal)
                        .put("offset", timer.offsetMillis).put("on", timer.on).put("kind", timer.kind.name())
                        .put("label", timer.label).put("alert", timer.alert)
                        .put("hour", timer.hour).put("minute", timer.minute).put("days", timer.days)
                        .put("slot", timer.slotMinutes).put("times", times));
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        preferences.edit().putString(KEY, rows.toString()).apply();
    }
}
