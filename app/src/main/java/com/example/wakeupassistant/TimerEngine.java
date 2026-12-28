package com.example.wakeupassistant;

import java.util.List;
import java.util.TimeZone;
import java.util.UUID;

public final class TimerEngine {
    private static final int EVENT_LIMIT = 200;
    private static final long GRACE_MILLIS = 60000;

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

    public enum Result { MISSED, REQUESTED, FAILED, BLOCKED, UNLOCK_TIMED_OUT }
    public interface Completion { void complete(Result result); }
    public interface Notifications { void show(String packageName, Result reason); }
    public interface TestAlarm { void schedule(String packageName, long atMillis); }
    public interface Wake {
        boolean request(String packageName);
        default void scheduled(String packageName, Completion completion) {
            completion.complete(request(packageName) ? Result.REQUESTED : Result.FAILED);
        }
    }

    public interface EventLog {
        List<Event> load();
        void save(List<Event> events);
    }

    private final EventLog log;

    private final Wake wake;
    private final Notifications notifications;
    private final Clock clock;
    private final Storage storage;
    private final Alarms alarms;

    public TimerEngine(Clock clock, Storage storage, Alarms alarms, Wake wake, EventLog log) {
        this(clock, storage, alarms, wake, log, (target, reason) -> {});
    }

    public TimerEngine(Clock clock, Storage storage, Alarms alarms, Wake wake, EventLog log,
                       Notifications notifications) {
        this.notifications = notifications;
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
        boolean requested = wake.request(packageName);
        record(new Event(requested ? Event.Kind.MANUAL_REQUESTED : Event.Kind.MANUAL_FAILED,
                packageName, clock.now().wallMillis));
        return requested;
    }

    public void testWake(String packageName, TestAlarm alarm) {
        alarm.schedule(packageName, clock.now().wallMillis + 10000);
    }

    public void fireTest(String packageName) {
        record(new Event(Event.Kind.TEST_FIRED, packageName, clock.now().wallMillis));
        scheduledWake(packageName);
    }

    private void scheduledWake(String packageName) {
        wake.scheduled(packageName, result -> {
            Event.Kind kind;
            switch (result) {
                case REQUESTED: kind = Event.Kind.WAKE_REQUESTED; break;
                case FAILED: kind = Event.Kind.WAKE_FAILED; break;
                case BLOCKED: kind = Event.Kind.BLOCKED; break;
                case UNLOCK_TIMED_OUT: kind = Event.Kind.UNLOCK_TIMED_OUT; break;
                default: throw new AssertionError(result);
            }
            record(new Event(kind, packageName, clock.now().wallMillis));
            if (result != Result.REQUESTED) notifications.show(packageName, result);
        });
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
                handleOccurrence(timers, i, now, false);
                return;
            }
        }
    }

    public void restore() {
        restore(false);
    }

    public void restart() {
        restore(true);
    }

    private void restore(boolean restarted) {
        Time now = clock.now();
        List<Timer> timers = timers();
        for (int i = 0; i < timers.size(); i++) {
            if (timers.get(i).on) handleOccurrence(timers, i, now, restarted);
        }
    }

    private void handleOccurrence(List<Timer> timers, int i, Time now, boolean restarted) {
        Timer timer = timers.get(i);
        if (timer.kind == Timer.Kind.COUNTDOWN) {
            // Older Android versions have no boot count. A boot broadcast or
            // elapsed time earlier than creation invalidates that saved clock.
            boolean sameBoot = now.boot == timer.boot && (now.boot >= 0 || (!restarted
                    && now.elapsedMillis >= timer.endElapsedMillis - timer.durationMillis));
            long remaining = sameBoot ? timer.endElapsedMillis - now.elapsedMillis
                    : timer.endMillis - now.wallMillis;
            timer = new Timer(timer.id, timer.packageName, timer.durationMillis,
                    now.wallMillis + remaining, now.elapsedMillis + remaining, now.boot, true);
        } else {
            long end = ClockSchedule.localOccurrence(timer, now.zone);
            timer = new Timer(timer.id, timer.packageName, 0, end, 0, -1, true, timer.kind,
                    timer.hour, timer.minute, timer.days, now.zone.getOffset(end));
        }
        long late = now.wallMillis - timer.endMillis;
        if (late < 0) {
            Timer previous = timers.get(i);
            if (previous.endMillis != timer.endMillis || previous.boot != timer.boot
                    || previous.endElapsedMillis != timer.endElapsedMillis
                    || previous.offsetMillis != timer.offsetMillis) {
                timers.set(i, timer);
                storage.save(timers);
            }
            restoreAlarm(timer, now);
            return;
        }
        boolean repeat = timer.kind == Timer.Kind.REPEATING;
        long end = repeat ? ClockSchedule.next(now.wallMillis, now.zone,
                timer.hour, timer.minute, timer.days) : timer.endMillis;
        Timer next = new Timer(timer.id, timer.packageName, timer.durationMillis, end,
                timer.endElapsedMillis, timer.boot, repeat, timer.kind,
                timer.hour, timer.minute, timer.days, now.zone.getOffset(end));
        timers.set(i, next);
        storage.save(timers);
        if (repeat) restoreAlarm(next, now);
        else alarms.cancel(timer.id);
        if (late > GRACE_MILLIS) {
            record(new Event(Event.Kind.MISSED, timer.packageName, now.wallMillis, late));
            notifications.show(timer.packageName, Result.MISSED);
            if (!repeat) return;
            // The oldest occurrence was missed, but a later one may still be due.
            long recent = ClockSchedule.next(now.wallMillis - GRACE_MILLIS - 1, now.zone,
                    timer.hour, timer.minute, timer.days);
            if (recent > now.wallMillis) return;
            late = now.wallMillis - recent;
        }
        record(new Event(Event.Kind.FIRED, timer.packageName, now.wallMillis, late));
        scheduledWake(timer.packageName);
    }

    private void restoreAlarm(Timer timer, Time now) {
        try {
            alarms.schedule(timer.id, timer.endMillis);
        } catch (SecurityException denied) {
            record(new Event(Event.Kind.ALARM_DENIED, timer.packageName, now.wallMillis));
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
                true, days == 0 ? Timer.Kind.ONE_TIME : Timer.Kind.REPEATING, hour, minute, days,
                now.zone.getOffset(end)), now);
    }

    private void saveNew(Timer timer, Time now) {
        List<Timer> timers = timers();
        timers.add(timer);
        alarms.schedule(timer.id, timer.endMillis);
        storage.save(timers);
        record(new Event(Event.Kind.SET, timer.packageName, now.wallMillis));
    }
}
