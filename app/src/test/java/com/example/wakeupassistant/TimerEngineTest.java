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
    private final TimerEngine engine = new TimerEngine(clock, storage, alarms, wakes::add);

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
                storage, alarms, wakes::add);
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
