package com.example.wakeupassistant;

import java.util.List;
import java.util.UUID;

public final class TimerEngine {
    public interface Clock { Time now(); }

    public static final class Time {
        public final long wallMillis;
        public final long elapsedMillis;
        public final int boot;

        public Time(long wallMillis, long elapsedMillis, int boot) {
            this.wallMillis = wallMillis;
            this.elapsedMillis = elapsedMillis;
            this.boot = boot;
        }
    }

    public interface Storage {
        List<Countdown> load();
        void save(List<Countdown> timers);
    }

    public interface Alarms {
        void cancel(String id);
        void schedule(String id, long atMillis);
    }

    public interface Wake { boolean request(String packageName); }

    private final Wake wake;
    private final Clock clock;
    private final Storage storage;
    private final Alarms alarms;

    public TimerEngine(Clock clock, Storage storage, Alarms alarms, Wake wake) {
        this.wake = wake;
        this.clock = clock;
        this.storage = storage;
        this.alarms = alarms;
    }

    public List<Countdown> timers() {
        return storage.load();
    }

    public void fire(String id) {
        List<Countdown> timers = timers();
        for (int i = 0; i < timers.size(); i++) {
            Countdown timer = timers.get(i);
            if (timer.on && timer.id.equals(id)) {
                timers.set(i, new Countdown(id, timer.packageName, timer.durationMillis,
                        timer.endMillis, timer.endElapsedMillis, timer.boot, false));
                storage.save(timers);
                wake.request(timer.packageName);
                return;
            }
        }
    }

    public void delete(String id) {
        List<Countdown> timers = timers();
        for (int i = 0; i < timers.size(); i++) {
            if (timers.get(i).id.equals(id)) {
                timers.remove(i);
                storage.save(timers);
                alarms.cancel(id);
                return;
            }
        }
    }

    public static long durationMillis(int hours, int minutes, int seconds) {
        long duration = ((hours * 60L + minutes) * 60 + seconds) * 1000;
        if (hours < 0 || minutes < 0 || minutes > 59 || seconds < 0 || seconds > 59
                || duration < 5000 || duration > 86400000) {
            throw new IllegalArgumentException("Invalid countdown duration");
        }
        return duration;
    }

    public void add(String packageName, int hours, int minutes, int seconds) {
        long duration = durationMillis(hours, minutes, seconds);
        Time now = clock.now();
        Countdown timer = new Countdown(UUID.randomUUID().toString(), packageName, duration,
                now.wallMillis + duration, now.elapsedMillis + duration, now.boot, true);
        List<Countdown> timers = timers();
        timers.add(timer);
        alarms.schedule(timer.id, timer.endMillis);
        storage.save(timers);
    }
}
