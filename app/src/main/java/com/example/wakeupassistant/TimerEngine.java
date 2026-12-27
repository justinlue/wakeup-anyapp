package com.example.wakeupassistant;

import java.util.List;
import java.util.UUID;

public final class TimerEngine {
    private static final int EVENT_LIMIT = 200;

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

    public interface EventLog {
        List<Event> load();
        void save(List<Event> events);
    }

    private final EventLog log;

    private final Wake wake;
    private final Clock clock;
    private final Storage storage;
    private final Alarms alarms;

    public TimerEngine(Clock clock, Storage storage, Alarms alarms, Wake wake, EventLog log) {
        this.log = log;
        this.wake = wake;
        this.clock = clock;
        this.storage = storage;
        this.alarms = alarms;
    }

    public List<Countdown> timers() {
        return storage.load();
    }

    public List<Event> events() {
        return log.load();
    }

    private void record(Event event) {
        List<Event> events = events();
        events.add(0, event);
        if (events.size() > EVENT_LIMIT) events.subList(EVENT_LIMIT, events.size()).clear();
        log.save(events);
    }

    public boolean manualWake(String packageName) {
        return requestAndRecord(packageName, Event.Kind.MANUAL_REQUESTED, Event.Kind.MANUAL_FAILED);
    }

    private boolean requestAndRecord(String packageName, Event.Kind success, Event.Kind failure) {
        boolean requested = wake.request(packageName);
        record(new Event(requested ? success : failure, packageName, clock.now().wallMillis));
        return requested;
    }

    public void fire(String id) {
        Time now = clock.now();
        List<Countdown> timers = timers();
        for (int i = 0; i < timers.size(); i++) {
            Countdown timer = timers.get(i);
            if (timer.on && timer.id.equals(id)) {
                timers.set(i, new Countdown(id, timer.packageName, timer.durationMillis,
                        timer.endMillis, timer.endElapsedMillis, timer.boot, false));
                storage.save(timers);
                long late = now.boot >= 0 && now.boot == timer.boot
                        ? now.elapsedMillis - timer.endElapsedMillis
                        : now.wallMillis - timer.endMillis;
                record(new Event(Event.Kind.FIRED, timer.packageName, now.wallMillis,
                        Math.max(0, late)));
                requestAndRecord(timer.packageName, Event.Kind.WAKE_REQUESTED, Event.Kind.WAKE_FAILED);
                return;
            }
        }
    }

    public void delete(String id) {
        List<Countdown> timers = timers();
        for (int i = 0; i < timers.size(); i++) {
            if (timers.get(i).id.equals(id)) {
                Countdown removed = timers.remove(i);
                storage.save(timers);
                alarms.cancel(id);
                record(new Event(Event.Kind.DELETED, removed.packageName, clock.now().wallMillis));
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
        record(new Event(Event.Kind.SET, packageName, now.wallMillis));
    }
}
