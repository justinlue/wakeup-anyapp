package com.example.wakeupassistant;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import static org.junit.Assert.*;

public class TimerEngineTest {
    private final Map<String, Long> scheduled = new HashMap<>();
    private List<Timer> saved = new ArrayList<>();
    private final TimerEngine.Storage storage = new TimerEngine.Storage() {
        @Override public boolean keepAliveEnabled() { return enabled; }
        public List<Timer> load() { return new ArrayList<>(saved); }
        public void save(List<Timer> timers) { saved = new ArrayList<>(timers); }
    };
    private final TimerEngine.Alarms alarms = new TimerEngine.Alarms() {
        public void cancel(String id) { scheduled.remove(id); }
        public void schedule(String id, long at) { scheduled.put(id, at); }
    };
    private TimerEngine.Time now = new TimerEngine.Time(100000, 9000, 2);
    private final TimerEngine.Clock clock = () -> now;
    private final List<String> wakes = new ArrayList<>();
    private List<Event> savedEvents = new ArrayList<>();
    private final TimerEngine.EventLog log = new TimerEngine.EventLog() {
        public List<Event> load() { return new ArrayList<>(savedEvents); }
        public void save(List<Event> events) { savedEvents = new ArrayList<>(events); }
    };
    private final TimerEngine engine = new TimerEngine(clock, storage, alarms, wakes::add, log);

    private final List<String> notices = new ArrayList<>();
    private TimerEngine.Completion pending;

    @Test public void uninstalledTargetSkipsWakeAndRecoversAtNextRepeatAfterReinstall() {
        List<String> installed = new ArrayList<>();
        installed.add("maps");
        TimerEngine timers = new TimerEngine(clock, storage, alarms, new TimerEngine.Wake() {
            public boolean request(String target) { return wakes.add(target); }
            @Override public boolean canLaunch(String target) { return installed.contains(target); }
        }, log, (target, reason) -> notices.add(target + "/" + reason));
        TimeZone utc = TimeZone.getTimeZone("UTC");
        now = new TimerEngine.Time(0, 0, 1, utc);
        timers.addRepeating("maps", 1, 0, 127);
        String id = timers.timers().get(0).id;
        installed.clear();
        now = new TimerEngine.Time(3600000, 3600000, 1, utc);
        timers.fire(id, 3600000);
        assertTrue(wakes.isEmpty());
        assertEquals(Event.Kind.WAKE_FAILED, timers.events().get(0).kind);
        assertEquals(java.util.Collections.singletonList("maps/UNAVAILABLE"), notices);
        assertTrue(timers.timers().get(0).on);
        assertEquals(Long.valueOf(90000000), scheduled.get(id));

        installed.add("maps");
        now = new TimerEngine.Time(90000000, 90000000, 1, utc);
        timers.fire(id, 90000000);
        assertEquals(java.util.Collections.singletonList("maps"), wakes);
        assertEquals(1, notices.size());
    }

    @Test public void picksInASpringGapShareOneAlertAndWakeWithTheFirstValidMinute() {
        TimeZone ny = TimeZone.getTimeZone("America/New_York");
        now = new TimerEngine.Time(1710046800000L, 0, 1, ny); // Midnight, March 10, 2024
        List<String> alerts = new ArrayList<>();
        TimerEngine timers = new TimerEngine(clock, storage, alarms, wakes::add, log,
                new TimerEngine.Notifications() {
                    public void show(String target, TimerEngine.Result reason) {}
                    public void alert() { alerts.add("alert"); }
                });
        timers.save(null, TimerDraft.repeating("maps", new TimeRange[]{
                new TimeRange(178, 181, 4)}, 127).options("", true), true);
        String id = timers.timers().get(0).id;
        long three = 1710054000000L; // 02:58 and 02:59 resolve to 03:00 EDT.
        assertEquals(three, scheduled.get(id).longValue());
        now = new TimerEngine.Time(three, 0, 1, ny);
        timers.fire(id, three);
        assertEquals(1, alerts.size());
        assertEquals(1, wakes.size());
        assertEquals(three + 60000L, scheduled.get(id).longValue());
    }

    @Test public void travellingIntoASpringGapCannotReplayTodaysRepeat() {
        TimerEngine midnight = at(1710028800000L, "UTC"); // 10 March 2024
        midnight.addRepeating("maps", 2, 30, 127);
        at(1710037800000L, "UTC").restore(); // 02:30 UTC
        at(1710046800000L, "America/New_York").restore(); // midnight in New York
        assertEquals(1710138600000L, midnight.timers().get(0).endMillis); // Monday 02:30 EDT
    }

    @Test public void testWakeAcceptsExactlyOneMinuteLateAndReportsLaterDeliveryAsMissed() {
        async.testWake("maps", scheduled::put);
        async.testWake("mail", scheduled::put);
        now = new TimerEngine.Time(170000, 79000, 2);
        async.fireTest("maps", scheduled.get("maps"));
        now = new TimerEngine.Time(170001, 79001, 2);
        async.fireTest("mail", scheduled.get("mail"));
        assertEquals(java.util.Collections.singletonList("maps"), wakes);
        assertEquals(java.util.Collections.singletonList("mail/MISSED"), notices);
        assertEquals(Event.Kind.MISSED, async.events().get(0).kind);
        assertEquals(60001, async.events().get(0).lateMillis);
    }

    @Test public void rollingBackTheClockCannotReplayAHandledRepeat() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        now = new TimerEngine.Time(21600000, 0, 1, utc);
        async.addRepeating("mail", 7, 30, 127);
        now = new TimerEngine.Time(27000000, 0, 1, utc);
        async.restore();
        now = new TimerEngine.Time(21600000, 0, 1, utc);
        async.restore();
        assertEquals(Long.valueOf(113400000), scheduled.get(saved.get(0).id));
        now = new TimerEngine.Time(27000000, 0, 1, utc);
        async.restore();
        assertEquals(java.util.Collections.singletonList("mail"), wakes);
    }

    @Test public void westwardTravelUsesTodayWhenTheChosenTimeIsAheadAgain() {
        now = new TimerEngine.Time(28800000, 0, 1, TimeZone.getTimeZone("UTC"));
        async.addOneTime("maps", 7, 30);
        async.addRepeating("mail", 7, 30, 16); // Thursday
        now = new TimerEngine.Time(28800000, 0, 1, TimeZone.getTimeZone("GMT-02:00"));
        async.restore();
        assertEquals(Long.valueOf(34200000), scheduled.get(saved.get(0).id));
        assertEquals(Long.valueOf(34200000), scheduled.get(saved.get(1).id));
        assertTrue(notices.isEmpty());
    }

    @Test public void earlierMissesDoNotSwallowTodaysOnTimeRepeat() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        now = new TimerEngine.Time(0, 0, 2, utc);
        async.addRepeating("maps", 1, 0, 127);
        now = new TimerEngine.Time(90060000, 1000, 3, utc);
        async.restart();
        async.restore();
        assertEquals(java.util.Collections.singletonList("maps/MISSED"), notices);
        assertEquals(java.util.Collections.singletonList("maps"), wakes);
        assertEquals(Long.valueOf(176400000), scheduled.get(saved.get(0).id));
    }

    @Test public void exactAlarmDenialLeavesFutureTimerForRetryAndStillProcessesOverdueTimers() {
        async.add("maps", 1, 0, 0);
        async.add("mail", 0, 0, 5);
        scheduled.clear();
        now = new TimerEngine.Time(200000, 109000, 2);
        TimerEngine denied = new TimerEngine(clock, storage, new TimerEngine.Alarms() {
            public void cancel(String id) {}
            public void schedule(String id, long at) { throw new SecurityException(); }
        }, wakes::add, log, (target, reason) -> notices.add(target + "/" + reason));
        denied.restore();
        assertEquals(java.util.Collections.singletonList("mail/MISSED"), notices);
        assertEquals(Event.Kind.ALARM_DENIED, denied.events().get(1).kind);
        assertTrue(denied.timers().get(0).on);
        async.restore();
        assertEquals(Long.valueOf(3700000), scheduled.get(saved.get(0).id));
    }

    @Test public void newZoneRetainsLocalClockTimesAndForwardJumpReportsSkippedTimes() {
        now = new TimerEngine.Time(0, 0, 2, TimeZone.getTimeZone("UTC"));
        async.addOneTime("maps", 7, 30);
        async.addRepeating("mail", 8, 0, 16); // Thursday
        TimeZone east = TimeZone.getTimeZone("GMT+02:00");
        now = new TimerEngine.Time(0, 0, 2, east);
        async.restore();
        assertEquals(Long.valueOf(19800000), scheduled.get(saved.get(0).id));
        assertEquals(Long.valueOf(21600000), scheduled.get(saved.get(1).id));
        now = new TimerEngine.Time(21900000, 1000, 2, east);
        async.restore();
        assertTrue(wakes.isEmpty());
        assertEquals(2, notices.size());
        assertEquals(Long.valueOf(626400000), scheduled.get(saved.get(1).id));
    }

    @Test public void withoutBootCountOnlyTheRestartBroadcastResetsElapsedTime() {
        now = new TimerEngine.Time(100000, 30000, -1);
        engine.add("mail", 0, 1, 0);
        now = new TimerEngine.Time(600000, 40000, -1);
        engine.restore();
        assertEquals(Long.valueOf(650000), scheduled.get(saved.get(0).id));
        now = new TimerEngine.Time(640000, 5000, -1);
        engine.restart();
        assertEquals(Long.valueOf(650000), scheduled.get(saved.get(0).id));
        now = new TimerEngine.Time(641000, 15000, -1);
        engine.restore();
        assertEquals(java.util.Collections.singletonList("mail"), wakes);
    }

    @Test public void restartCountsPowerOffTimeThenElapsedTimeSurvivesClockAndZoneChanges() {
        async.add("maps", 0, 0, 10);
        async.add("mail", 0, 5, 0);
        now = new TimerEngine.Time(200000, 2000, 3);
        async.restart();
        assertEquals(java.util.Collections.singletonList("maps/MISSED"), notices);
        assertTrue(wakes.isEmpty());
        assertEquals(Long.valueOf(400000), scheduled.get(saved.get(1).id));
        now = new TimerEngine.Time(500000, 12000, 3, TimeZone.getTimeZone("GMT+02:00"));
        async.restore();
        assertEquals(Long.valueOf(690000), scheduled.get(saved.get(1).id));
        async.fire(saved.get(1).id, 400000);
        assertTrue(wakes.isEmpty());
    }

    @Test public void reopeningCollapsesSeveralMissedDaysAndRestoresFutureAlarmsOnce() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        now = new TimerEngine.Time(0, 0, 1, utc);
        async.addRepeating("maps", 1, 0, 127);
        async.addOneTime("mail", 2, 0);
        scheduled.clear();
        now = new TimerEngine.Time(3 * 86400000L + 7200000, 0, 2, utc);
        async.restore();
        scheduled.clear();
        async.restore();
        assertEquals(java.util.Arrays.asList("maps/MISSED", "mail/MISSED"), notices);
        assertTrue(wakes.isEmpty());
        assertFalse(async.timers().get(1).on);
        assertEquals(1, scheduled.size());
        assertEquals(Long.valueOf(349200000L), scheduled.get(saved.get(0).id));
    }

    @Test public void exactlyAMinuteLateFiresButOneMillisecondLaterOnlyOffersATap() {
        async.add("maps", 0, 0, 5);
        async.add("mail", 0, 0, 10);
        now = new TimerEngine.Time(165000, 74000, 2);
        async.fire(saved.get(0).id, 105000);
        now = new TimerEngine.Time(170001, 79001, 2);
        async.fire(saved.get(1).id, 110000);
        assertEquals(java.util.Collections.singletonList("maps"), wakes);
        assertEquals(java.util.Collections.singletonList("mail/MISSED"), notices);
        assertFalse(async.timers().get(1).on);
        assertEquals(Event.Kind.MISSED, async.events().get(0).kind);
        assertEquals(60001, async.events().get(0).lateMillis);
    }

    @Test public void onlyFailedRequestsLeaveANotification() {
        async.fireTest("maps", now.wallMillis);
        pending.complete(TimerEngine.Result.REQUESTED);
        assertEquals(Event.Kind.WAKE_REQUESTED, async.events().get(0).kind);
        assertTrue(notices.isEmpty());
        async.fireTest("notes", now.wallMillis);
        pending.complete(TimerEngine.Result.FAILED);
        assertEquals(Event.Kind.WAKE_FAILED, async.events().get(0).kind);
        assertEquals("notes/FAILED", notices.get(0));
    }

    @Test public void unlockTimeoutOffersRetryForFiredTimer() {
        async.add("mail", 0, 0, 5);
        now = new TimerEngine.Time(105000, 14000, 2);
        async.fire(async.timers().get(0).id, 105000);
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
        async.fireTest("maps", now.wallMillis);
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
        receiver.fire(id, 105000);
        receiver.fire(id, 105000);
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
        restarted.fire(engine.timers().get(0).id, 105000);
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

    @Test public void switchingOffCancelsAndReusingRestartsTheWholeCountdown() {
        engine.add("mail", 0, 0, 10);
        String id = engine.timers().get(0).id;
        engine.setOn(id, false);
        assertFalse(engine.timers().get(0).on);
        assertFalse(scheduled.containsKey(id));
        now = new TimerEngine.Time(110000, 19000, 2);
        engine.fire(id, 110000);
        assertTrue(wakes.isEmpty());
        engine.setOn(id, true);
        assertEquals(Long.valueOf(120000), scheduled.get(id));
        assertEquals(29000, engine.timers().get(0).endElapsedMillis);
    }

    @Test public void switchingOnAfterChosenTimeUsesTomorrowOrNextChosenDay() {
        TimerEngine start = at(0, "UTC"); // Thursday
        start.addOneTime("maps", 0, 1);
        start.addRepeating("notes", 0, 1, 16);
        for (Timer timer : start.timers()) {
            start.setOn(timer.id, false);
            at(120000, "UTC").setOn(timer.id, true);
        }
        assertEquals(86460000, start.timers().get(0).endMillis);
        assertEquals(604860000, start.timers().get(1).endMillis);
    }

    @Test public void repeatedHourPlacesNextWeeksMatchOutsideSevenDays() {
        // Nov 2 2024 at 12:00 EDT. Next Saturday at noon is 169 hours away.
        TimerEngine saturday = at(1730563200000L, "America/New_York");
        saturday.addRepeating("notes", 12, 0, 64);
        assertTrue(saturday.save(null, TimerDraft.repeating("maps", 12, 0, 64), false));
    }

    @Test public void warnsBeforeSavingWhenOnlyLaterRepeatsCoincide() {
        TimerEngine start = at(0, "UTC"); // Thursday
        start.addRepeating("notes", 7, 0, 16 | 1); // Thursday and Sunday
        int fridaySunday = 32 | 1;
        assertFalse(start.save(null, TimerDraft.repeating("maps", 7, 0, fridaySunday), false));
        assertEquals(1, scheduled.size());
        assertEquals(1, start.timers().size());
        assertTrue(start.save(null, TimerDraft.repeating("maps", 7, 0, fridaySunday), true));
        start.setOn(start.timers().get(0).id, false);
        String id = start.timers().get(1).id;
        assertTrue(start.save(id, TimerDraft.repeating("maps", 7, 0, fridaySunday), false));
    }

    @Test public void missedRepeatKeepsLabelAndAlertsOnlyForTheNextTimelyFire() {
        List<String> results = new ArrayList<>();
        TimerEngine receiver = new TimerEngine(clock, storage, alarms, wakes::add, log,
                new TimerEngine.Notifications() {
                    public void show(String target, TimerEngine.Result reason) { results.add(reason.name()); }
                    public void alert() { results.add("alert"); }
                });
        now = new TimerEngine.Time(0, 0, 1, TimeZone.getTimeZone("UTC"));
        receiver.save(null, TimerDraft.repeating("maps", 0, 1, 127).options("Trip", true), false);
        now = new TimerEngine.Time(120001, 0, 2, TimeZone.getTimeZone("UTC"));
        receiver.restart();
        assertEquals(java.util.Collections.singletonList("MISSED"), results);
        assertEquals("Trip", receiver.timers().get(0).label);
        now = new TimerEngine.Time(86460000, 0, 2, TimeZone.getTimeZone("UTC"));
        receiver.restore();
        assertEquals(java.util.Arrays.asList("MISSED", "alert"), results);
        assertEquals(java.util.Collections.singletonList("maps"), wakes);
    }

    @Test public void newestAlarmArrivingFirstStillWakesInCreationOrderAndAlertsOnlyOnce() {
        List<String> alerts = new ArrayList<>();
        TimerEngine receiver = new TimerEngine(clock, storage, alarms, wakes::add, log,
                new TimerEngine.Notifications() {
                    public void show(String target, TimerEngine.Result reason) {}
                    public void alert() { alerts.add("alert"); }
                });
        receiver.add("notes", 0, 0, 5);
        receiver.save(null, TimerDraft.countdown("maps", 0, 0, 5).options("Trip", true), true);
        List<Timer> timers = receiver.timers();
        now = new TimerEngine.Time(105000, 14000, 2);
        receiver.fire("deleted", 105000);
        assertTrue(wakes.isEmpty());
        receiver.fire(timers.get(1).id, 105000);
        receiver.fire(timers.get(0).id, 105000);
        assertEquals(java.util.Arrays.asList("notes", "maps"), wakes);
        assertEquals(1, alerts.size());
        assertTrue(receiver.timers().get(1).alert);
        assertEquals("Trip", receiver.timers().get(1).label);
    }

    @Test public void editingRestartsCountdownAndKeepsCreationOrderAndId() {
        engine.addOneTime("notes", 7, 45);
        engine.add("music", 1, 0, 0);
        String id = engine.timers().get(0).id;
        engine.setOn(id, false);
        assertTrue(engine.save(id, TimerDraft.countdown("mail", 0, 0, 20).options("Inbox", true), false));
        assertTrue(engine.timers().get(0).on);
        now = new TimerEngine.Time(110000, 19000, 2);
        assertTrue(engine.save(id, TimerDraft.countdown("mail", 0, 0, 20).options("Inbox", true), false));
        Timer updated = engine.timers().get(0);
        assertEquals(2, engine.timers().size());
        assertEquals(id, updated.id);
        assertEquals("mail", updated.packageName);
        assertEquals("Inbox", updated.label);
        assertTrue(updated.alert);
        assertTrue(updated.on);
        assertEquals(39000, updated.endElapsedMillis);
        assertEquals(Long.valueOf(130000), scheduled.get(id));
        engine.fire(id, 120000);
        assertTrue(wakes.isEmpty());
    }

    @Test public void savesMinimumCountdownAndSchedulesItsFireTime() {
        engine.add("maps", 0, 0, 5);
        Timer timer = engine.timers().get(0);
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
        List<Timer> timers = engine.timers();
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
        reopened.fire(id, 105000);
        reopened.fire(id, 105000);
        assertEquals(1, wakes.size());
        assertEquals("maps", wakes.get(0));
        assertFalse(reopened.timers().get(0).on);
        assertTrue(reopened.timers().get(1).on);
        reopened.delete(id);
        reopened.fire(id, 105000);
        assertEquals(1, wakes.size());
    }

    private TimerEngine at(long millis, String zone) {
        return new TimerEngine(() -> new TimerEngine.Time(millis, 0, 1, TimeZone.getTimeZone(zone)),
                storage, alarms, wakes::add, log);
    }

    @Test public void randomFiresStayDistinctAndReachBothEndsAcrossManyDays() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        now = new TimerEngine.Time(0, 0, 1, utc);
        TimerEngine timers = reopen(42);
        timers.addRepeating("maps", new TimeRange[]{new TimeRange(1111, 1120, 3)}, 127);
        String id = timers.timers().get(0).id;
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (int day = 0; day < 90; day++) {
            long previous = 1110;
            for (int i = 0; i < 3; i++) {
                long fire = scheduled.get(id);
                assertEquals(0, fire % 60000L);
                long minute = fire / 60000L - day * 1440L;
                assertTrue(minute > previous && minute <= 1120);
                previous = minute;
                seen.add(minute);
                now = new TimerEngine.Time(fire, 0, 1, utc);
                timers.fire(id, fire);
            }
        }
        assertEquals(270, wakes.size());
        assertEquals(10, seen.size());
    }

    private final TimeZone utcZone = TimeZone.getTimeZone("UTC");
    private final TimeRange evening = new TimeRange(1111, 1120, 3); // 18:31–18:40

    private TimerEngine reopen(long seed) {
        return new TimerEngine(clock, storage, alarms, wakes::add, log,
                (target, reason) -> {}, new java.util.Random(seed));
    }

    private void fireThree(TimerEngine timers, String id, int lastMinute) {
        int before = wakes.size();
        for (int i = 0; i < 3; i++) {
            long fire = scheduled.get(id);
            assertTrue(fire > now.wallMillis && fire <= lastMinute * 60000L);
            now = new TimerEngine.Time(fire, 0, 1, utcZone);
            timers.fire(id, fire);
        }
        assertEquals(before + 3, wakes.size());
    }

    @Test public void restartReportsSeveralMissesOnceAndStillFiresTheDuePick() {
        now = new TimerEngine.Time(0, 0, 1, utcZone);
        async.addRepeating("maps", new TimeRange[]{new TimeRange(60, 64, 5)}, 127);
        String id = async.timers().get(0).id;
        now = new TimerEngine.Time(63 * 60000L + 1, 0, 2, utcZone);
        async.restart();
        async.restore();
        assertEquals(java.util.Collections.singletonList("maps/MISSED"), notices);
        assertEquals(java.util.Collections.singletonList("maps"), wakes);
        assertEquals(1, async.events().get(0).lateMillis);
        assertEquals(Long.valueOf(64 * 60000L), scheduled.get(id));
        now = new TimerEngine.Time(64 * 60000L, 0, 2, utcZone);
        async.restore();
        assertEquals(2, wakes.size());
    }

    @Test public void powerOffOvernightPicksTheWholeRangeAndSkipsOnlyExpiredMinutes() {
        now = new TimerEngine.Time(0, 0, 1, utcZone);
        async.addRepeating("maps", new TimeRange[]{new TimeRange(60, 64, 5)}, 127);
        String id = async.timers().get(0).id;
        now = new TimerEngine.Time(86400000L + 62 * 60000L + 1, 0, 2, utcZone);
        async.restart();
        assertEquals(java.util.Collections.singletonList("maps/MISSED"), notices);
        assertEquals(java.util.Collections.singletonList("maps"), wakes);
        assertEquals(Long.valueOf(86400000L + 63 * 60000L), scheduled.get(id));
    }

    @Test public void rollingBackBeforeSavingRestoresTheSkippedRangeAndKeepsLaterPicks() {
        now = new TimerEngine.Time(1119 * 60000L, 0, 1, utcZone);
        TimerEngine timers = reopen(7);
        timers.addRepeating("maps", new TimeRange[]{evening, new TimeRange(1200, 1259, 1)}, 127);
        String id = timers.timers().get(0).id;
        long later = scheduled.get(id);
        now = new TimerEngine.Time(1117 * 60000L, 0, 1, utcZone);
        reopen(42).restore();
        assertEquals(Long.valueOf(1118 * 60000L), scheduled.get(id));
        fireThree(timers, id, 1120);
        assertEquals(later, scheduled.get(id).longValue());
        now = new TimerEngine.Time(0, 0, 1, utcZone);
        reopen(3).restore();
        assertEquals(later, scheduled.get(id).longValue());
    }

    @Test public void rollingBackToAnEarlierDatePreservesTheNextDaysSavedMinutes() {
        now = new TimerEngine.Time(1119 * 60000L, 0, 1, utcZone);
        TimerEngine timers = reopen(17);
        timers.addRepeating("maps", new TimeRange[]{evening}, 127);
        String id = timers.timers().get(0).id;
        long tomorrow = scheduled.get(id);
        now = new TimerEngine.Time(1117 * 60000L, 0, 1, utcZone);
        timers = reopen(99);
        timers.restart();
        fireThree(timers, id, 1120);
        assertEquals(tomorrow, scheduled.get(id).longValue());
    }

    @Test public void rollbackRestoresTheOmittedMorningBeforeReturningToTheSavedEvening() {
        long hour = 3600000L;
        long monday = 4 * 86400000L;
        long tuesday = monday + 24 * hour;
        now = new TimerEngine.Time(tuesday + 12 * hour, 0, 1, utcZone);
        TimerEngine timers = reopen(42);
        timers.addRepeating("maps", new TimeRange[]{
                TimeRange.fixed(7 * 60), TimeRange.fixed(21 * 60)}, 127);
        String id = timers.timers().get(0).id;
        assertEquals(tuesday + 21 * hour, scheduled.get(id).longValue());

        now = new TimerEngine.Time(monday + 6 * hour, 0, 1, utcZone);
        timers.restore();
        for (int time : new int[]{7, 21}) {
            long fire = monday + time * hour;
            assertEquals(fire, scheduled.get(id).longValue());
            now = new TimerEngine.Time(fire, 0, 1, utcZone);
            timers.fire(id, fire);
        }
        assertEquals(tuesday + 7 * hour, scheduled.get(id).longValue());
        assertFalse(timers.save(null, TimerDraft.oneTime("mail", 7, 0), false));
        now = new TimerEngine.Time(tuesday + 7 * hour, 0, 1, utcZone);
        timers.fire(id, now.wallMillis);
        assertEquals(tuesday + 21 * hour, scheduled.get(id).longValue());
    }

    @Test public void restartAndWestwardTravelKeepBothRemainingRandomMinutes() {
        now = new TimerEngine.Time(0, 0, 1, utcZone);
        TimerEngine timers = reopen(42);
        timers.addRepeating("maps", new TimeRange[]{evening}, 127);
        String id = timers.timers().get(0).id;
        long first = scheduled.get(id);
        now = new TimerEngine.Time(first, 0, 1, utcZone);
        timers.fire(id, first);
        long second = scheduled.get(id);
        scheduled.clear();
        now = new TimerEngine.Time(first, 0, 2, utcZone);
        timers = reopen(11);
        timers.restart();
        assertEquals(second, scheduled.get(id).longValue());

        // Compare the remaining alarms with an uninterrupted run of the same seed.
        TimerEngineTest baseline = new TimerEngineTest();
        baseline.now = new TimerEngine.Time(0, 0, 1, utcZone);
        TimerEngine uninterrupted = baseline.reopen(42);
        uninterrupted.addRepeating("maps", new TimeRange[]{evening}, 127);
        String other = uninterrupted.timers().get(0).id;
        baseline.now = new TimerEngine.Time(first, 0, 1, utcZone);
        uninterrupted.restore();
        TimeZone west = TimeZone.getTimeZone("GMT-02:00");
        now = new TimerEngine.Time(first, 0, 2, west);
        timers.restore();
        for (int i = 0; i < 2; i++) {
            long expected = baseline.scheduled.get(other);
            assertEquals(expected + 7200000L, scheduled.get(id).longValue());
            baseline.now = new TimerEngine.Time(expected, 0, 1, utcZone);
            uninterrupted.restore();
            now = new TimerEngine.Time(expected + 7200000L, 0, 2, west);
            timers.restore();
        }
        assertEquals(3, wakes.size());
    }

    @Test public void rangeAcrossSpringGapResumesAtTheFirstValidMinute() {
        String zone = "America/New_York";
        TimerEngine timers = at(1710046800000L, zone);
        timers.addRepeating("maps", new TimeRange[]{new TimeRange(119, 120, 2)}, 127);
        String id = timers.timers().get(0).id;
        assertEquals(Long.valueOf(1710053940000L), scheduled.get(id)); // 01:59 EST
        at(1710053940000L, zone).restore();
        assertEquals(Long.valueOf(1710054000000L), scheduled.get(id)); // 03:00 EDT
        at(1710054000000L, zone).restart();
        assertEquals(2, wakes.size());
        assertEquals(Long.valueOf(1710136740000L), scheduled.get(id)); // Monday 01:59 EDT
    }

    @Test public void repeatedHourCannotReplayARangeAfterItsLastPick() {
        String zone = "America/New_York";
        TimerEngine timers = at(1730606400000L, zone);
        timers.addRepeating("maps", new TimeRange[]{new TimeRange(90, 91, 2)}, 127);
        at(1730611800000L, zone).restore(); // 01:30 EDT
        at(1730611860000L, zone).restore();
        at(1730615400000L, zone).restart(); // 01:30 EST
        assertEquals(2, wakes.size());
        assertEquals(1730701800000L, timers.timers().get(0).endMillis);
    }

    @Test public void savingAt1835FitsThreeFiresIntoTheFiveRemainingMinutes() {
        now = new TimerEngine.Time(1115 * 60000L, 0, 1, utcZone);
        TimerEngine timers = reopen(42);
        timers.addRepeating("maps", new TimeRange[]{evening}, 127);
        String id = timers.timers().get(0).id;
        fireThree(timers, id, 1120);
        assertTrue(scheduled.get(id) > 86400000L);
    }

    @Test public void savingAt1839SkipsTodayEvenAfterReopeningAndFiresThreeTimesNextThursday() {
        now = new TimerEngine.Time(1119 * 60000L, 0, 1, utcZone);
        TimerEngine timers = reopen(3);
        timers.addRepeating("maps", new TimeRange[]{evening}, 16); // Thursday only
        String id = timers.timers().get(0).id;
        long next = scheduled.get(id);
        assertTrue(next >= (7 * 1440 + 1111) * 60000L);
        timers = reopen(4);
        timers.restore();
        assertEquals(next, scheduled.get(id).longValue());
        fireThree(timers, id, 7 * 1440 + 1120);
        assertTrue(scheduled.get(id) >= 14 * 86400000L);
    }

    @Test public void skippingOneRangeStillLeavesTheLaterRangeToday() {
        now = new TimerEngine.Time(1119 * 60000L, 0, 1, utcZone);
        TimerEngine timers = reopen(3);
        timers.addRepeating("maps", new TimeRange[]{evening, TimeRange.fixed(1140)}, 127);
        String id = timers.timers().get(0).id;
        assertEquals(Long.valueOf(1140 * 60000L), scheduled.get(id));
        now = new TimerEngine.Time(1140 * 60000L, 0, 1, utcZone);
        timers.fire(id, now.wallMillis);
        assertEquals(1, wakes.size());
    }

    @Test public void switchingOnPartwayThroughTheRangeRestartsTheWholeCountIfItFits() {
        now = new TimerEngine.Time(0, 0, 1, utcZone);
        TimerEngine timers = reopen(3);
        timers.addRepeating("maps", new TimeRange[]{evening}, 127);
        String id = timers.timers().get(0).id;
        timers.setOn(id, false);
        now = new TimerEngine.Time(1117 * 60000L, 0, 1, utcZone);
        timers.setOn(id, true);
        fireThree(timers, id, 1120);
        assertTrue(scheduled.get(id) > 86400000L);
    }

    @Test public void reopeningKeepsTheNextFireAndOnlySavingTheLabelRestartsTodaysCount() {
        now = new TimerEngine.Time(0, 0, 1, utcZone);
        TimerEngine timers = reopen(3);
        TimerDraft draft = TimerDraft.repeating("maps", new TimeRange[]{evening}, 127);
        timers.save(null, draft, true);
        String id = timers.timers().get(0).id;
        fireThree(timers, id, 1115); // This seed finishes with five minutes still available.
        long next = scheduled.get(id);
        assertTrue(next > 86400000L);
        timers = reopen(4);
        timers.restore();
        assertEquals(next, scheduled.get(id).longValue());
        timers.save(id, draft.options("Evening", false), true);
        long today = scheduled.get(id);
        timers = reopen(5);
        timers.restore();
        assertEquals(today, scheduled.get(id).longValue());
        fireThree(timers, id, 1120);
        assertTrue(scheduled.get(id) > 86400000L);
    }

    @Test public void fullRangeAlertsAtEveryMinuteAndFixedRangeIgnoresCount() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        now = new TimerEngine.Time(0, 0, 1, utc);
        List<String> alerts = new ArrayList<>();
        TimerEngine timers = new TimerEngine(clock, storage, alarms, wakes::add, log,
                new TimerEngine.Notifications() {
                    public void show(String target, TimerEngine.Result reason) {}
                    public void alert() { alerts.add("alert"); }
                }, new java.util.Random(17));
        timers.save(null, TimerDraft.repeating("maps", new TimeRange[]{
                new TimeRange(1, 3, 3), new TimeRange(5, 5, 0)}, 16).options("", true), true);
        String id = timers.timers().get(0).id;
        for (long fire : new long[]{60000, 120000, 180000, 300000}) {
            assertEquals(Long.valueOf(fire), scheduled.get(id));
            now = new TimerEngine.Time(fire, 0, 1, utc);
            timers.fire(id, fire);
        }
        assertEquals(4, alerts.size());
        assertEquals(4, wakes.size());
        assertEquals(Long.valueOf(604860000), scheduled.get(id)); // next Thursday
    }

    @Test public void repeatingFiresAtAllSixClockTimesEveryChosenDay() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        now = new TimerEngine.Time(0, 0, 1, utc); // Thursday
        TimeRange[] times = {TimeRange.fixed(9 * 60), TimeRange.fixed(11 * 60 + 3),
                TimeRange.fixed(13 * 60 + 24), TimeRange.fixed(15 * 60 + 7),
                TimeRange.fixed(16 * 60 + 20), TimeRange.fixed(19 * 60 + 30)};
        engine.addRepeating("maps", times, 127);
        String id = engine.timers().get(0).id;
        long[] fires = {32400000L, 39780000L, 48240000L, 54420000L, 58800000L, 70200000L};
        for (int i = 0; i < fires.length; i++) {
            assertEquals(fires[i], engine.timers().get(0).endMillis);
            now = new TimerEngine.Time(fires[i], 0, 1, utc);
            engine.fire(id, fires[i]);
            assertEquals(i + 1, wakes.size());
            assertEquals("maps", wakes.get(i));
        }
        assertEquals(32400000L + 86400000L, engine.timers().get(0).endMillis);
    }

    @Test public void onlyEnabledRangesAreSavedAndTheyFireInStartOrder() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        now = new TimerEngine.Time(0, 0, 1, utc);
        TimeRange[] ranges = {null, TimeRange.fixed(11 * 60 + 3), null, null,
                TimeRange.fixed(9 * 60), null};
        engine.addRepeating("maps", ranges, 127);
        Timer timer = engine.timers().get(0);
        assertEquals(2, timer.ranges.length);
        assertEquals(9 * 60, timer.ranges[0].start);
        assertEquals(9 * 60, timer.ranges[0].end);
        assertEquals(1, timer.ranges[0].count);
        assertEquals(11 * 60 + 3, timer.ranges[1].start);
        assertEquals(32400000L, timer.endMillis);
        now = new TimerEngine.Time(32400000L, 0, 1, utc);
        engine.fire(timer.id, 32400000L);
        assertEquals(39780000L, engine.timers().get(0).endMillis);
        now = new TimerEngine.Time(39780000L, 0, 1, utc);
        engine.fire(timer.id, 39780000L);
        assertEquals(32400000L + 86400000L, engine.timers().get(0).endMillis);
    }

    @Test public void repeatingTimesFollowSelectedWeekdaysInChronologicalOrder() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        now = new TimerEngine.Time(0, 0, 1, utc); // Thursday
        TimeRange[] times = {TimeRange.fixed(9 * 60), TimeRange.fixed(11 * 60 + 3)};
        engine.addRepeating("maps", times, 2); // Monday only
        Timer timer = engine.timers().get(0);
        assertEquals(378000000L, timer.endMillis); // Monday 09:00
        now = new TimerEngine.Time(378000000L, 0, 1, utc);
        engine.fire(timer.id, 378000000L);
        assertEquals(385380000L, engine.timers().get(0).endMillis); // Monday 11:03
        now = new TimerEngine.Time(385380000L, 0, 1, utc);
        engine.fire(timer.id, 385380000L);
        assertEquals(982800000L, engine.timers().get(0).endMillis); // next Monday 09:00
    }

    @Test public void invalidRangesAreRefusedWithSpecificMessagesBeforeScheduling() {
        assertEquals("End time cannot be earlier than start time.",
                assertThrows(IllegalArgumentException.class, () -> engine.addRepeating("maps",
                        new TimeRange[]{new TimeRange(10, 9, 1)}, 127)).getMessage());
        assertEquals("Count must be at least 1.",
                assertThrows(IllegalArgumentException.class, () -> engine.addRepeating("maps",
                        new TimeRange[]{new TimeRange(10, 12, 0)}, 127)).getMessage());
        assertEquals("Maximum count for this range is 3.",
                assertThrows(IllegalArgumentException.class, () -> engine.addRepeating("maps",
                        new TimeRange[]{new TimeRange(10, 12, 4)}, 127)).getMessage());
        for (int minute : new int[]{10, 11, 12}) {
            assertEquals("Time ranges cannot share a minute.",
                    assertThrows(IllegalArgumentException.class, () -> engine.addRepeating("maps",
                            new TimeRange[]{TimeRange.fixed(minute), null, new TimeRange(10, 12, 1)},
                            127)).getMessage());
        }
        assertTrue(scheduled.isEmpty());
        assertTrue(engine.timers().isEmpty());
    }

    @Test public void invalidRepeatingRangesAreRefused() {
        assertThrows(IllegalArgumentException.class, () ->
                engine.addRepeating("maps", new TimeRange[]{null, null}, 127));
        assertThrows(IllegalArgumentException.class, () ->
                engine.addRepeating("maps", new TimeRange[]{TimeRange.fixed(9 * 60), null}, 0));
        assertThrows(IllegalArgumentException.class, () ->
                engine.addRepeating("maps", new TimeRange[]{TimeRange.fixed(24 * 60)}, 127));
        assertThrows(IllegalArgumentException.class, () ->
                engine.addRepeating("maps", new TimeRange[]{TimeRange.fixed(-1)}, 127));
        assertThrows(IllegalArgumentException.class, () ->
                engine.addRepeating("maps", new TimeRange[]{
                        TimeRange.fixed(1), TimeRange.fixed(2), TimeRange.fixed(3),
                        TimeRange.fixed(4), TimeRange.fixed(5), TimeRange.fixed(6),
                        TimeRange.fixed(7)}, 127));
        assertTrue(engine.timers().isEmpty());
        assertTrue(scheduled.isEmpty());
    }

    @Test public void sharedEndpointWarnsEvenWhenOnlyOneMinuteIsPickedPerRange() {
        now = new TimerEngine.Time(0, 0, 1, TimeZone.getTimeZone("UTC")); // Thursday
        TimerEngine timers = reopen(42);
        timers.addRepeating("notes", new TimeRange[]{new TimeRange(60, 90, 1)}, 16);
        TimerDraft maps = TimerDraft.repeating("maps",
                new TimeRange[]{new TimeRange(90, 120, 1)}, 16);
        assertFalse(timers.save(null, maps, false));
        assertEquals(1, timers.timers().size());
        assertEquals(1, scheduled.size());
        assertEquals(1, timers.events().size());
        assertTrue(timers.save(null, maps, true));
        assertEquals(2, timers.timers().size());
        assertEquals(2, scheduled.size());
    }

    @Test public void countdownConflictsOnlyInItsClockMinuteEvenWhenSavedBetweenMinutes() {
        TimerEngine timers = at(30000, "UTC"); // Thursday 00:00:30
        timers.add("notes", 1, 0, 20); // 01:00:50
        assertTrue(timers.save(null, TimerDraft.repeating("maps",
                new TimeRange[]{new TimeRange(61, 70, 1)}, 16), false));
        assertFalse(timers.save(null, TimerDraft.repeating("mail",
                new TimeRange[]{new TimeRange(50, 60, 1)}, 16), false));
    }

    @Test public void oneTimeOnlyWarnsForTheDayItsMinuteFallsInAnActiveRange() {
        TimerEngine timers = at(0, "UTC"); // Thursday
        TimeRange[] range = {new TimeRange(60, 90, 1)};
        timers.addRepeating("notes", range, 32); // Friday
        assertTrue(timers.save(null, TimerDraft.oneTime("maps", 1, 15), false));
        assertFalse(timers.save(null, TimerDraft.repeating("mail", range, 16), false));
        timers.setOn(timers.timers().get(1).id, false);
        assertTrue(timers.save(null, TimerDraft.repeating("mail", range, 16), false));
        assertTrue(timers.save(null, TimerDraft.repeating("music",
                new TimeRange[]{new TimeRange(91, 120, 1)}, 16), false));
    }

    @Test public void aRangeSkippedTodayCannotConflictWithTodaysOneTime() {
        TimerEngine timers = at(89 * 60000L, "UTC");
        timers.addOneTime("maps", 1, 30);
        assertTrue(timers.save(null, TimerDraft.repeating("mail",
                new TimeRange[]{new TimeRange(60, 90, 3), TimeRange.fixed(120)}, 127), false));
    }

    @Test public void conflictWarningChecksEveryRepeatingRange() {
        TimerEngine start = at(0, "UTC"); // Thursday
        start.addRepeating("notes", 11, 0, 127);
        assertFalse(start.save(null, TimerDraft.repeating("maps",
                new TimeRange[]{TimeRange.fixed(9 * 60), TimeRange.fixed(11 * 60)}, 127), false));
        assertTrue(start.save(null, TimerDraft.repeating("maps",
                new TimeRange[]{TimeRange.fixed(9 * 60), TimeRange.fixed(11 * 60)}, 127), true));
    }

    @Test public void missedEarlierRangeStillFiresAnotherRangeWithinTheGraceWindow() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        now = new TimerEngine.Time(0, 0, 1, utc);
        TimeRange[] times = {TimeRange.fixed(9 * 60), TimeRange.fixed(9 * 60 + 5)};
        engine.addRepeating("maps", times, 127);
        String id = engine.timers().get(0).id;
        now = new TimerEngine.Time(32760000L, 0, 2, utc); // 09:06, second Fire 60s late
        engine.restore();
        assertEquals(Long.valueOf(118800000L), scheduled.get(id)); // next day 09:00
        assertEquals(java.util.Collections.singletonList("maps"), wakes);
        assertEquals(Event.Kind.WAKE_REQUESTED, engine.events().get(0).kind);
        assertEquals(Event.Kind.FIRED, engine.events().get(1).kind);
        assertEquals(Event.Kind.MISSED, engine.events().get(2).kind);
    }

    @Test public void oneTimeUsesTodayOrTomorrowAndSwitchesOffAfterMidnight() {
        TimerEngine evening = at(86340000L, "UTC");
        evening.addOneTime("maps", 0, 0);
        evening.addOneTime("mail", 23, 59);
        Timer midnight = evening.timers().get(0);
        assertEquals(Long.valueOf(86400000L), scheduled.get(midnight.id));
        assertEquals(172740000L, evening.timers().get(1).endMillis);
        at(86400000L, "UTC").fire(midnight.id, midnight.endMillis);
        assertFalse(evening.timers().get(0).on);
        assertEquals("maps", wakes.get(0));
        at(86400000L, "UTC").addOneTime("notes", 0, 1);
        assertEquals(86460000L, evening.timers().get(2).endMillis);
    }

    @Test public void repeatingRequiresSelectedDaysAndValidClockTime() {
        assertThrows(IllegalArgumentException.class, () -> engine.addRepeating("maps", 9, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> engine.addRepeating("maps", 9, 0, 128));
        assertThrows(IllegalArgumentException.class, () -> engine.addOneTime("maps", 24, 0));
        assertThrows(IllegalArgumentException.class, () -> engine.addOneTime("maps", 0, 60));
        assertTrue(engine.timers().isEmpty());
        assertTrue(scheduled.isEmpty());
    }

    @Test public void saturdayToSundayThenOneWeekLaterIgnoresOldDelivery() {
        // Epoch day 2 is Saturday, 3 January 1970.
        TimerEngine saturday = at(172800000L, "UTC");
        saturday.addRepeating("maps", 0, 0, 1);
        Timer sunday = saturday.timers().get(0);
        assertEquals(Long.valueOf(259200000L), scheduled.get(sunday.id));
        TimerEngine receiver = at(259200000L, "UTC");
        receiver.fire(sunday.id, sunday.endMillis);
        Timer next = receiver.timers().get(0);
        assertTrue(next.on);
        assertEquals(864000000L, next.endMillis);
        assertEquals(Long.valueOf(next.endMillis), scheduled.get(next.id));
        at(next.endMillis, "UTC").fire(next.id, sunday.endMillis);
        assertEquals(1, wakes.size());
        assertEquals(next.endMillis, receiver.timers().get(0).endMillis);
    }

    @Test public void dailySpringGapUsesFirstValidMinuteThenReturnsToChosenTime() {
        String zone = "America/New_York";
        TimerEngine midnight = at(1710046800000L, zone); // March 10, 2024
        midnight.addRepeating("maps", 2, 30, 127);
        Timer timer = midnight.timers().get(0);
        assertEquals(1710054000000L, timer.endMillis); // 03:00 EDT
        at(timer.endMillis, zone).fire(timer.id, timer.endMillis);
        assertEquals(1710138600000L, midnight.timers().get(0).endMillis); // Monday 02:30 EDT
    }

    @Test public void dailyFallOverlapUsesFirstOccurrenceOnly() {
        String zone = "America/New_York";
        TimerEngine midnight = at(1730606400000L, zone); // November 3, 2024
        midnight.addRepeating("maps", 1, 30, 127);
        Timer timer = midnight.timers().get(0);
        assertEquals(1730611800000L, timer.endMillis); // 01:30 EDT
        at(timer.endMillis, zone).fire(timer.id, timer.endMillis);
        assertEquals(1730701800000L, midnight.timers().get(0).endMillis); // Monday 01:30 EST
    }

    private Timer ongoing;

    @Test public void refusedKeepAliveIsLoggedWithoutCancellingTheTimer() {
        TimerEngine refused = new TimerEngine(clock, storage, alarms, wakes::add, log,
                new TimerEngine.Notifications() {
                    public void show(String target, TimerEngine.Result reason) {}
                    @Override public void keepAlive(Timer next) { throw new IllegalStateException(); }
                });
        refused.add("mail", 0, 0, 5);
        assertEquals(Event.Kind.KEEP_ALIVE_FAILED, refused.events().get(0).kind);
        assertEquals(Long.valueOf(105000), scheduled.get(refused.timers().get(0).id));
    }

    private boolean enabled = true;
    private final TimerEngine withKeepAlive = new TimerEngine(clock, storage, alarms, wakes::add, log,
            new TimerEngine.Notifications() {
                public void show(String target, TimerEngine.Result reason) {}
                @Override public void keepAlive(Timer next) { ongoing = next; }
            });

    @Test public void keepAliveTracksTheEarliestEnabledTimerUntilTheLastOneFires() {
        withKeepAlive.add("mail", 0, 0, 10);
        assertEquals("mail", ongoing.packageName);
        withKeepAlive.add("maps", 0, 0, 5);
        assertEquals("maps", ongoing.packageName);
        withKeepAlive.setOn(ongoing.id, false);
        assertEquals("mail", ongoing.packageName);
        now = new TimerEngine.Time(110000, 19000, 2);
        withKeepAlive.fire(ongoing.id, 110000);
        assertNull(ongoing);
    }

    @Test public void switchingOffKeepAliveLeavesAlarmsAndHonorsThePreferenceAfterRestart() {
        withKeepAlive.add("maps", 0, 1, 0);
        String id = ongoing.id;
        enabled = false;
        withKeepAlive.refreshKeepAlive();
        assertNull(ongoing);
        assertEquals(Long.valueOf(160000), scheduled.get(id));
        now = new TimerEngine.Time(115000, 500, 3);
        withKeepAlive.restart();
        assertNull(ongoing);
        assertEquals(Long.valueOf(160000), scheduled.get(id));
        enabled = true;
        withKeepAlive.restart();
        assertEquals("maps", ongoing.packageName);
        withKeepAlive.delete(id);
        assertNull(ongoing);
    }
}
