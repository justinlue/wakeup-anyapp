package com.example.wakeupassistant;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class TimerEngineTest {
    private final Map<String, Long> scheduled = new HashMap<>();
    private List<Countdown> saved = new ArrayList<>();
    private final TimerEngine.Storage storage = new TimerEngine.Storage() {
        public List<Countdown> load() { return new ArrayList<>(saved); }
        public void save(List<Countdown> timers) { saved = new ArrayList<>(timers); }
    };
    private final TimerEngine.Alarms alarms = new TimerEngine.Alarms() {
        public void cancel(String id) { scheduled.remove(id); }
        public void schedule(String id, long at) { scheduled.put(id, at); }
    };
    private final TimerEngine.Clock clock = () -> new TimerEngine.Time(100000, 9000, 2);
    private final List<String> wakes = new ArrayList<>();
    private List<Event> savedEvents = new ArrayList<>();
    private final TimerEngine.EventLog log = new TimerEngine.EventLog() {
        public List<Event> load() { return new ArrayList<>(savedEvents); }
        public void save(List<Event> events) { savedEvents = new ArrayList<>(events); }
    };
    private final TimerEngine engine = new TimerEngine(clock, storage, alarms, wakes::add, log);

    private final List<String> notices = new ArrayList<>();
    private TimerEngine.Completion pending;

    @Test public void onlyFailedRequestsLeaveANotification() {
        async.fireTest("maps");
        pending.complete(TimerEngine.Result.REQUESTED);
        assertEquals(Event.Kind.WAKE_REQUESTED, async.events().get(0).kind);
        assertTrue(notices.isEmpty());
        async.fireTest("notes");
        pending.complete(TimerEngine.Result.FAILED);
        assertEquals(Event.Kind.WAKE_FAILED, async.events().get(0).kind);
        assertEquals("notes/FAILED", notices.get(0));
    }

    @Test public void unlockTimeoutOffersRetryForFiredTimer() {
        async.add("mail", 0, 0, 5);
        async.fire(async.timers().get(0).id);
        assertTrue(notices.isEmpty());
        pending.complete(TimerEngine.Result.UNLOCK_TIMED_OUT);
        assertEquals(Event.Kind.UNLOCK_TIMED_OUT, async.events().get(0).kind);
        assertEquals("mail/UNLOCK_TIMED_OUT", notices.get(0));
    }
    private final TimerEngine async = new TimerEngine(clock, storage, alarms, new TimerEngine.Wake() {
        public boolean request(String target) { return wakes.add(target); }
        public void scheduled(String target, TimerEngine.Completion completion) {
            wakes.add(target);
            pending = completion;
        }
    }, log, (target, reason) -> notices.add(target + "/" + reason));

    @Test public void blockedTestWakeOffersRetryWithoutCreatingATimer() {
        async.testWake("maps", scheduled::put);
        assertTrue(async.timers().isEmpty());
        assertEquals(1, scheduled.size());
        assertEquals(Long.valueOf(110000), scheduled.get("maps"));
        async.fireTest("maps");
        assertEquals("maps", wakes.get(0));
        assertEquals(Event.Kind.TEST_FIRED, async.events().get(0).kind);
        pending.complete(TimerEngine.Result.BLOCKED);
        assertEquals(Event.Kind.BLOCKED, async.events().get(0).kind);
        assertEquals("maps/BLOCKED", notices.get(0));
    }

    @Test public void recordsSettingAndDeletingWithNewestEventFirstAfterReopening() {
        engine.add("maps", 0, 0, 5);
        String id = engine.timers().get(0).id;
        engine.delete(id);
        engine.delete(id);
        List<Event> events = new TimerEngine(clock, storage, alarms, wakes::add, log).events();
        assertEquals(2, events.size());
        assertEquals(Event.Kind.DELETED, events.get(0).kind);
        assertEquals("maps", events.get(0).packageName);
        assertEquals(Event.Kind.SET, events.get(1).kind);
        assertEquals("maps", events.get(1).packageName);
        assertEquals(100000, events.get(1).atMillis);
    }

    @Test public void fireLogsElapsedLatenessAndOneWakeResultEvenIfWallClockChanged() {
        engine.add("mail", 0, 0, 5);
        String id = engine.timers().get(0).id;
        TimerEngine receiver = new TimerEngine(() -> new TimerEngine.Time(500000, 14350, 2),
                storage, alarms, wakes::add, log);
        receiver.fire(id);
        receiver.fire(id);
        List<Event> events = engine.events();
        assertEquals(3, events.size());
        assertEquals(Event.Kind.WAKE_REQUESTED, events.get(0).kind);
        assertEquals("mail", events.get(0).packageName);
        assertEquals(Event.Kind.FIRED, events.get(1).kind);
        assertEquals(350, events.get(1).lateMillis);
        assertEquals(500000, events.get(1).atMillis);
    }

    @Test public void distinguishesFailedTimerWakeFromBothManualWakeOutcomesAfterRestart() {
        engine.add("mail", 0, 0, 5);
        TimerEngine restarted = new TimerEngine(() -> new TimerEngine.Time(106500, 1000, 3),
                storage, alarms, target -> false, log);
        restarted.fire(engine.timers().get(0).id);
        assertFalse(restarted.manualWake("maps"));
        assertTrue(engine.manualWake("notes"));
        List<Event> events = engine.events();
        assertEquals(Event.Kind.MANUAL_REQUESTED, events.get(0).kind);
        assertEquals("notes", events.get(0).packageName);
        assertEquals(Event.Kind.MANUAL_FAILED, events.get(1).kind);
        assertEquals("maps", events.get(1).packageName);
        assertEquals(Event.Kind.WAKE_FAILED, events.get(2).kind);
        assertEquals(1500, events.get(3).lateMillis);
    }

    @Test public void onlyNewestTwoHundredEventsSurviveReopeningEvenWithIdenticalTimes() {
        for (int i = 0; i < 202; i++) engine.manualWake("app" + i);
        List<Event> events = new TimerEngine(clock, storage, alarms, wakes::add, log).events();
        assertEquals(200, events.size());
        assertEquals("app201", events.get(0).packageName);
        assertEquals("app2", events.get(199).packageName);
    }

    @Test public void savesMinimumCountdownAndSchedulesItsFireTime() {
        engine.add("maps", 0, 0, 5);
        Countdown timer = engine.timers().get(0);
        assertEquals("maps", timer.packageName);
        assertTrue(timer.on);
        assertEquals(105000, timer.endMillis);
        assertEquals(14000, timer.endElapsedMillis);
        assertEquals(2, timer.boot);
        assertEquals(Long.valueOf(105000), scheduled.get(timer.id));
    }

    @Test public void refusesOutOfRangeInputWithoutCreatingAnAlarm() {
        assertThrows(IllegalArgumentException.class, () -> engine.add("maps", 0, 0, 4));
        assertThrows(IllegalArgumentException.class, () -> engine.add("maps", 24, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> engine.add("maps", 0, 60, 0));
        assertThrows(IllegalArgumentException.class, () -> engine.add("maps", 0, 0, 60));
        assertThrows(IllegalArgumentException.class, () -> engine.add("maps", 1, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> engine.add("maps", Integer.MAX_VALUE, 0, 0));
        assertTrue(engine.timers().isEmpty());
        assertTrue(scheduled.isEmpty());
        engine.add("maps", 24, 0, 0);
        assertEquals(86500000, engine.timers().get(0).endMillis);
    }

    @Test public void deletingOneOfSeveralCountdownsOnlyCancelsThatAlarm() {
        engine.add("maps", 1, 20, 15);
        engine.add("mail", 0, 1, 0);
        engine.add("maps", 1, 20, 15);
        List<Countdown> timers = engine.timers();
        assertEquals("maps", timers.get(0).packageName);
        assertEquals("mail", timers.get(1).packageName);
        assertEquals("maps", timers.get(2).packageName);
        assertEquals(3, scheduled.size());
        engine.delete(timers.get(0).id);
        assertEquals(2, engine.timers().size());
        assertFalse(scheduled.containsKey(timers.get(0).id));
        assertEquals(Long.valueOf(160000), scheduled.get(timers.get(1).id));
        assertEquals(Long.valueOf(4915000), scheduled.get(timers.get(2).id));
    }

    @Test public void deliveryAfterReopeningFiresOnlyOnceAndLeavesTheCountdownOff() {
        engine.add("maps", 0, 0, 5);
        engine.add("mail", 0, 0, 10);
        String id = engine.timers().get(0).id;
        TimerEngine reopened = new TimerEngine(() -> new TimerEngine.Time(105000, 14000, 2),
                storage, alarms, wakes::add, log);
        reopened.fire(id);
        reopened.fire(id);
        assertEquals(1, wakes.size());
        assertEquals("maps", wakes.get(0));
        assertFalse(reopened.timers().get(0).on);
        assertTrue(reopened.timers().get(1).on);
        reopened.delete(id);
        reopened.fire(id);
        assertEquals(1, wakes.size());
    }
}
