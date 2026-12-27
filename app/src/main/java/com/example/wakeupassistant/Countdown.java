package com.example.wakeupassistant;

public final class Countdown {
    public final String id;
    public final String packageName;
    public final long durationMillis;
    public final long endMillis;
    public final long endElapsedMillis;
    public final int boot;
    public final boolean on;

    public Countdown(String id, String packageName, long durationMillis, long endMillis,
                     long endElapsedMillis, int boot, boolean on) {
        this.id = id;
        this.packageName = packageName;
        this.durationMillis = durationMillis;
        this.endMillis = endMillis;
        this.endElapsedMillis = endElapsedMillis;
        this.boot = boot;
        this.on = on;
    }
}
