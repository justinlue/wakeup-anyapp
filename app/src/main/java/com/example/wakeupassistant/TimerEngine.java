package com.example.wakeupassistant;

import java.util.BitSet;
import java.util.Calendar;
import java.util.List;
import java.util.Random;
import java.util.TimeZone;
import java.util.UUID;

public final class TimerEngine {
    private static final long GRACE_MILLIS = 60000L;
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
        default boolean keepAliveEnabled() { return true; }
        List<Timer> load();
        void save(List<Timer> timers);
    }

    public interface Alarms {
        void cancel(String id);
        void schedule(String id, long atMillis);
    }

    public enum Result { REQUESTED, FAILED, BLOCKED, UNLOCK_TIMED_OUT, MISSED, UNAVAILABLE }
    public interface Completion { void complete(Result result); }
    public interface Notifications {
        void show(String packageName, Result reason);
        default void alert() {}
        default void keepAlive(Timer next) {}
    }
    public interface TestAlarm { void schedule(String packageName, long atMillis); }
    public interface Wake {
        default boolean canLaunch(String packageName) { return true; }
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
    private final Random random;

    public TimerEngine(Clock clock, Storage storage, Alarms alarms, Wake wake, EventLog log) {
        this(clock, storage, alarms, wake, log, (target, reason) -> {});
    }

    public TimerEngine(Clock clock, Storage storage, Alarms alarms, Wake wake, EventLog log,
                       Notifications notifications) {
        this(clock, storage, alarms, wake, log, notifications, new Random());
    }

    public TimerEngine(Clock clock, Storage storage, Alarms alarms, Wake wake, EventLog log,
                       Notifications notifications, Random random) {
        this.random = random;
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

    public Timer nextKeepAliveTimer() {
        if (!storage.keepAliveEnabled()) return null;
        Timer next = null;
        for (Timer timer : timers()) {
            if (timer.on && (next == null || timer.endMillis < next.endMillis)) next = timer;
        }
        return next;
    }

    public void refreshKeepAlive() {
        Timer next = nextKeepAliveTimer();
        try {
            notifications.keepAlive(next);
        } catch (SecurityException | IllegalStateException denied) {
            keepAliveFailed(next);
        }
    }

    void keepAliveFailed(Timer next) {
        record(new Event(Event.Kind.KEEP_ALIVE_FAILED,
                next == null ? "" : next.packageName, clock.now().wallMillis));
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

    private boolean missed(String packageName, Time now, long late) {
        if (late <= GRACE_MILLIS) return false;
        record(new Event(Event.Kind.MISSED, packageName, now.wallMillis, late));
        notifications.show(packageName, Result.MISSED);
        return true;
    }

    public void fireTest(String packageName, long scheduledMillis) {
        Time now = clock.now();
        long late = now.wallMillis - scheduledMillis;
        if (missed(packageName, now, late)) return;
        record(new Event(Event.Kind.TEST_FIRED, packageName, now.wallMillis, late));
        scheduledWake(packageName);
    }

    private void scheduledWake(String packageName) {
        if (!wake.canLaunch(packageName)) {
            record(new Event(Event.Kind.WAKE_FAILED, packageName, clock.now().wallMillis));
            notifications.show(packageName, Result.UNAVAILABLE);
            return;
        }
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
        for (Timer delivered : timers) {
            if (delivered.on && delivered.id.equals(id) && delivered.endMillis == occurrenceMillis) {
                // The platform may deliver equal-time alarms in any order.
                for (int i = 0; i < timers.size(); i++) {
                    Timer timer = timers.get(i);
                    if (timer.on && timer.endMillis == occurrenceMillis) {
                        handleOccurrence(timers, i, now, false);
                    }
                }
                refreshKeepAlive();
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
        refreshKeepAlive();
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
            timer = timer.withState(
                    now.wallMillis + remaining, now.elapsedMillis + remaining, now.boot, true, timer.offsetMillis);
        } else if (timer.kind == Timer.Kind.REPEATING) {
            restoreRepeating(timers, i, now);
            return;
        } else {
            long end = ClockSchedule.localOccurrence(timer, now.zone);
            int slot = timer.slotMinutes;
            if (end > now.wallMillis) {
                // A rollback can make an earlier local date eligible again.
                ClockSchedule.Next candidate = ClockSchedule.nextSlot(now.wallMillis,
                        now.zone, timer.ranges, timer.days);
                long local = candidate.millis + now.zone.getOffset(candidate.millis);
                if (ClockSchedule.chosenLocalTime(candidate.minutes, local)
                        > timer.handledThroughLocal) {
                    end = candidate.millis;
                    slot = candidate.minutes;
                }
            }
            timer = timer.withState(end, 0, -1, true, now.zone.getOffset(end),
                    timer.handledThroughLocal, slot);
        }
        long late = now.wallMillis - timer.endMillis;
        if (late < 0) {
            Timer previous = timers.get(i);
            if (previous.endMillis != timer.endMillis || previous.boot != timer.boot
                    || previous.endElapsedMillis != timer.endElapsedMillis
                    || previous.offsetMillis != timer.offsetMillis
                    || previous.slotMinutes != timer.slotMinutes) {
                timers.set(i, timer);
                storage.save(timers);
            }
            restoreAlarm(timer, now);
            return;
        }
        timers.set(i, timer.withState(timer.endMillis, timer.endElapsedMillis, timer.boot, false,
                timer.offsetMillis));
        storage.save(timers);
        alarms.cancel(timer.id);
        if (!missed(timer.packageName, now, late)) fireTimer(timer, now, late);
    }

    private void restoreRepeating(List<Timer> timers, int i, Time now) {
        Timer timer = timers.get(i);
        DailyPicks picks = timer.picks == null ? DailyPicks.legacy(timer, now.zone) : timer.picks;
        long today = ClockSchedule.chosenLocalTime(0, now.wallMillis + now.zone.getOffset(now.wallMillis));
        long handled = timer.handledThroughLocal;
        if (today <= picks.day && today > handled && picks.instant(now.zone) > now.wallMillis) {
            picks = picks.reconsider(timer, now.wallMillis, now.zone, random);
        }
        long oldest = now.wallMillis - picks.instant(now.zone);
        List<Long> due = new java.util.ArrayList<>();
        while (true) {
            long late = now.wallMillis - picks.instant(now.zone);
            if (late < 0) break;
            if (late <= GRACE_MILLIS) due.add(late);
            handled = picks.day + picks.minutes[picks.index] * 60000L;
            DailyPicks remaining = picks.advance();
            picks = remaining != null ? remaining : picks.following(timer, today, random);
        }
        Timer next = timer.withPicks(picks, now.zone, handled);
        if (timer.picks != picks || timer.endMillis != next.endMillis
                || timer.offsetMillis != next.offsetMillis) {
            timers.set(i, next);
            storage.save(timers);
        }
        restoreAlarm(next, now);
        missed(timer.packageName, now, oldest);
        for (long late : due) fireTimer(timer, now, late);
    }

    private void fireTimer(Timer timer, Time now, long late) {
        record(new Event(Event.Kind.FIRED, timer.packageName, now.wallMillis, late));
        if (timer.alert) notifications.alert();
        scheduledWake(timer.packageName);
    }

    private void restoreAlarm(Timer timer, Time now) {
        try {
            alarms.schedule(timer.id, timer.endMillis);
        } catch (SecurityException denied) {
            record(new Event(Event.Kind.ALARM_DENIED, timer.packageName, now.wallMillis));
        }
    }

    public void setOn(String id, boolean on) {
        List<Timer> timers = timers();
        int index = indexOf(timers, id);
        Timer timer = timers.get(index);
        if (timer.on == on) return;
        if (on) {
            Time now = clock.now();
            schedule(timers, index, enable(timer, now), now);
        } else {
            alarms.cancel(id);
            timers.set(index, timer.withState(timer.endMillis, timer.endElapsedMillis, timer.boot, false, timer.offsetMillis));
            storage.save(timers);
            refreshKeepAlive();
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
                refreshKeepAlive();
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
        save(null, TimerDraft.countdown(packageName, hours, minutes, seconds), true);
    }

    public void addOneTime(String packageName, int hour, int minute) {
        save(null, TimerDraft.oneTime(packageName, hour, minute), true);
    }

    public void addRepeating(String packageName, int hour, int minute, int days) {
        save(null, TimerDraft.repeating(packageName, hour, minute, days), true);
    }

    public void addRepeating(String packageName, TimeRange[] ranges, int days) {
        save(null, TimerDraft.repeating(packageName, ranges, days), true);
    }

    // A null id creates a Timer. Replacing a row retains its creation order.
    public boolean save(String id, TimerDraft draft, boolean allowConflict) {
        Time now = clock.now();
        Timer timer = draft.build(id == null ? UUID.randomUUID().toString() : id);
        List<Timer> timers = timers();
        int index = id == null ? timers.size() : indexOf(timers, id);
        Timer enabled = enable(timer, now);
        if (!allowConflict && conflicts(enabled, timers, now)) return false;
        schedule(timers, index, enabled, now);
        return true;
    }

    private static boolean conflicts(Timer candidate, List<Timer> timers, Time now) {
        BitSet times = possibleMinutes(candidate, now);
        for (Timer timer : timers) {
            if (!timer.on || timer.id.equals(candidate.id)) continue;
            if (times.intersects(possibleMinutes(timer, now))) return true;
        }
        return false;
    }

    private static BitSet possibleMinutes(Timer timer, Time now) {
        long limit = now.wallMillis + 7 * 86400000L;
        BitSet minutes = new BitSet();
        if (timer.kind != Timer.Kind.REPEATING) {
            if (timer.endMillis > now.wallMillis && timer.endMillis <= limit) {
                minutes.set(clockMinute(timer.endMillis, now));
            }
            return minutes;
        }

        // Step through local dates, then resolve each possible minute as the scheduler does.
        Calendar day = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        day.setTimeInMillis(ClockSchedule.chosenLocalTime(0,
                now.wallMillis + now.zone.getOffset(now.wallMillis)));
        long last = limit + now.zone.getOffset(limit);
        for (; day.getTimeInMillis() <= last; day.add(Calendar.DATE, 1)) {
            if ((timer.days & Weekday.bit(day.get(Calendar.DAY_OF_WEEK))) == 0) continue;
            for (TimeRange range : timer.ranges) {
                if (!rangePending(timer.picks, day.getTimeInMillis(), range)) continue;
                for (int minute = range.start; minute <= range.end; minute++) {
                    long at = ClockSchedule.resolve(day.getTimeInMillis() + minute * 60000L, now.zone);
                    if (at > now.wallMillis && at <= limit) {
                        minutes.set(clockMinute(at, now));
                    }
                }
            }
        }
        return minutes;
    }

    // Picks tell us which ranges were skipped or completed. A pending range
    // contributes every possible future minute, regardless of its random draws.
    private static boolean rangePending(DailyPicks picks, long day, TimeRange range) {
        if (picks == null || day > picks.day) return true;
        if (day < picks.day) return false;
        for (int i = picks.index; i < picks.minutes.length; i++) {
            if (picks.minutes[i] >= range.start) return picks.minutes[i] <= range.end;
        }
        return false;
    }

    // Countdowns can end between minute boundaries, as can the time of saving.
    private static int clockMinute(long at, Time now) {
        return (int) (at / 60000L - now.wallMillis / 60000L);
    }

    private static int indexOf(List<Timer> timers, String id) {
        for (int i = 0; i < timers.size(); i++) {
            if (timers.get(i).id.equals(id)) return i;
        }
        throw new IllegalArgumentException("Unknown timer");
    }

    private Timer enable(Timer timer, Time now) {
        if (timer.kind == Timer.Kind.COUNTDOWN) {
            return timer.withState(now.wallMillis + timer.durationMillis,
                    now.elapsedMillis + timer.durationMillis, now.boot, true, timer.offsetMillis);
        }
        if (timer.kind == Timer.Kind.REPEATING) {
            return timer.withPicks(DailyPicks.start(timer, now.wallMillis, now.zone, random),
                    now.zone, Long.MIN_VALUE);
        }
        ClockSchedule.Next next = ClockSchedule.nextSlot(now.wallMillis, now.zone,
                timer.ranges, timer.days);
        long end = next.millis;
        return timer.withState(end, 0, -1, true, now.zone.getOffset(end), Long.MIN_VALUE,
                next.minutes);
    }

    private void schedule(List<Timer> timers, int index, Timer timer, Time now) {
        alarms.schedule(timer.id, timer.endMillis);
        if (index == timers.size()) timers.add(timer);
        else timers.set(index, timer);
        storage.save(timers);
        record(new Event(Event.Kind.SET, timer.packageName, now.wallMillis));
        refreshKeepAlive();
    }
}
