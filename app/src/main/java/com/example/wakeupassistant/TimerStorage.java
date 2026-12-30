package com.example.wakeupassistant;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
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
                TimeRange[] ranges = readRanges(row, kind, hour, minute);
                int minuteOfDay = row.has("slot") ? row.optInt("slot", -1)
                        : (kind == Timer.Kind.COUNTDOWN ? -1 : hour * 60 + minute);
                timers.add(new Timer(row.getString("id"), row.getString("package"),
                        row.getLong("duration"), row.getLong("end"), row.getLong("elapsedEnd"),
                        row.getInt("boot"), row.getBoolean("on"), kind,
                        hour, minute, row.optInt("days"),
                        row.optString("label", ""), row.optBoolean("alert", false),
                        row.optInt("offset", Integer.MIN_VALUE),
                        row.optLong("handledThroughLocal", Long.MIN_VALUE), ranges, minuteOfDay, readPicks(row)));
            }
            return timers;
        } catch (JSONException e) {
            throw new IllegalStateException("Invalid Timer storage", e);
        }
    }

    private static DailyPicks readPicks(JSONObject row) throws JSONException {
        JSONArray future = row.optJSONArray("laterPicks");
        DailyPicks later = null;
        if (future != null) {
            for (int i = future.length() - 1; i >= 0; i--) {
                later = readDay(future.getJSONObject(i), later);
            }
        }
        return readDay(row, later);
    }

    private static DailyPicks readDay(JSONObject row, DailyPicks later) throws JSONException {
        JSONArray saved = row.optJSONArray("picks");
        if (saved == null) return null;
        int[] minutes = new int[saved.length()];
        for (int i = 0; i < minutes.length; i++) minutes[i] = saved.getInt(i);
        return new DailyPicks(row.getLong("pickedDay"), minutes, row.getInt("pickIndex"), later);
    }

    private static JSONObject writeDay(JSONObject row, DailyPicks picks) throws JSONException {
        JSONArray minutes = new JSONArray();
        for (int minute : picks.minutes) minutes.put(minute);
        return row.put("pickedDay", picks.day).put("picks", minutes).put("pickIndex", picks.index);
    }

    private static TimeRange[] readRanges(JSONObject row, Timer.Kind kind, int hour, int minute)
            throws JSONException {
        JSONArray saved = row.optJSONArray("ranges");
        if (saved != null) {
            TimeRange[] ranges = new TimeRange[saved.length()];
            for (int i = 0; i < ranges.length; i++) {
                JSONObject range = saved.getJSONObject(i);
                ranges[i] = new TimeRange(range.getInt("start"), range.getInt("end"),
                        range.getInt("count"));
            }
            return Timer.orderedRanges(ranges);
        }

        // Before multiple times, clock Timers stored only hour and minute.
        JSONArray times = row.optJSONArray("times");
        if (times == null) return Timer.defaultRanges(kind, hour, minute);
        TimeRange[] ranges = new TimeRange[Math.min(times.length(), Timer.MAX_RANGES)];
        for (int i = 0; i < ranges.length; i++) {
            Object value = times.get(i);
            // Disabled rows were saved as "NaN" or null.
            if (value instanceof Number) ranges[i] = TimeRange.fixed(((Number) value).intValue());
        }
        return Timer.orderedRanges(ranges);
    }

    @Override public void save(List<Timer> timers) {
        JSONArray rows = new JSONArray();
        try {
            for (Timer timer : timers) {
                JSONArray ranges = new JSONArray();
                for (TimeRange range : timer.ranges) {
                    ranges.put(new JSONObject().put("start", range.start).put("end", range.end)
                            .put("count", range.count));
                }
                JSONObject row = new JSONObject().put("id", timer.id).put("package", timer.packageName)
                        .put("duration", timer.durationMillis).put("end", timer.endMillis)
                        .put("elapsedEnd", timer.endElapsedMillis).put("boot", timer.boot)
                        .put("handledThroughLocal", timer.handledThroughLocal)
                        .put("offset", timer.offsetMillis).put("on", timer.on).put("kind", timer.kind.name())
                        .put("label", timer.label).put("alert", timer.alert)
                        .put("hour", timer.hour).put("minute", timer.minute).put("days", timer.days)
                        .put("slot", timer.pendingMinute).put("ranges", ranges);
                if (timer.picks != null) {
                    writeDay(row, timer.picks);
                    JSONArray future = new JSONArray();
                    for (DailyPicks p = timer.picks.later; p != null; p = p.later) {
                        future.put(writeDay(new JSONObject(), p));
                    }
                    if (future.length() > 0) row.put("laterPicks", future);
                }
                rows.put(row);
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        preferences.edit().putString(KEY, rows.toString()).apply();
    }
}
