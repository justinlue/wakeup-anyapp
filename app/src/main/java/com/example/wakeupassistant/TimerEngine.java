package com.example.wakeupassistant;

import java.util.List;
import java.util.TimeZone;
import java.util.UUID;

public final class TimerEngine {
    private static final int EVENT_LIMIT = 200;

    public interface Clock { Time now(); }

    public static final class Time {
        public final long wallMillis;
        public final long elapsedMillis;
        public final int boot;
        public final TimeZone zone;

        public Time(long wallMillis, long elapsedMillis, int boot) {
            this(wallMillis, elapsedMillis, boot, TimeZone.getDefault());
        }

        public Time(long wallMillis, long elapsedMillis, int boot, TimeZone zone) {
            this.zone = zone;
            this.wallMillis = wallMillis;
            this.elapsedMillis = elapsedMillis;
            this.boot = boot;
        }
    }

    public interface Storage {
        List<Timer> load();
        void save(List<Timer> timers);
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

    public List<Timer> timers() {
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

    void fireLegacyCountdown(String id) {
        for (Timer timer : timers()) {
            if (timer.kind == Timer.Kind.COUNTDOWN && timer.id.equals(id)) {
                fire(id, timer.endMillis);
                return;
            }
        }
    }

    public void fire(String id, long occurrenceMillis) {
        Time now = clock.now();
        List<Timer> timers = timers();
        for (int i = 0; i < timers.size(); i++) {
            Timer timer = timers.get(i);
            if (timer.on && timer.id.equals(id) && timer.endMillis == occurrenceMillis) {
                boolean repeat = timer.kind == Timer.Kind.REPEATING;
                long end = repeat ? ClockSchedule.next(Math.max(now.wallMillis, timer.endMillis),
                        now.zone, timer.hour, timer.minute, timer.days) : timer.endMillis;
                if (repeat) alarms.schedule(id, end);
                timers.set(i, new Timer(id, timer.packageName, timer.durationMillis, end,
                        timer.endElapsedMillis, timer.boot, repeat, timer.kind,
                        timer.hour, timer.minute, timer.days));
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
        List<Timer> timers = timers();
        for (int i = 0; i < timers.size(); i++) {
            if (timers.get(i).id.equals(id)) {
                Timer removed = timers.remove(i);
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
        Timer timer = new Timer(UUID.randomUUID().toString(), packageName, duration,
                now.wallMillis + duration, now.elapsedMillis + duration, now.boot, true);
        saveNew(timer, now);
    }

    public void addOneTime(String packageName, int hour, int minute) {
        addClockTimer(packageName, hour, minute, 0);
    }

    public void addRepeating(String packageName, int hour, int minute, int days) {
        if (days < 1 || days > 127) throw new IllegalArgumentException("Choose at least one day");
        addClockTimer(packageName, hour, minute, days);
    }

    private void addClockTimer(String packageName, int hour, int minute, int days) {
        Time now = clock.now();
        long end = ClockSchedule.next(now.wallMillis, now.zone, hour, minute, days);
        saveNew(new Timer(UUID.randomUUID().toString(), packageName, 0, end, 0, -1,
                true, days == 0 ? Timer.Kind.ONE_TIME : Timer.Kind.REPEATING, hour, minute, days), now);
    }

    private void saveNew(Timer timer, Time now) {
        List<Timer> timers = timers();
        timers.add(timer);
        alarms.schedule(timer.id, timer.endMillis);
        storage.save(timers);
        record(new Event(Event.Kind.SET, timer.packageName, now.wallMillis));
    }
}
