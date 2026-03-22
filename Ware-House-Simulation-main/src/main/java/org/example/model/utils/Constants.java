package org.example.model.utils;

public class Constants {

    public static final double RECEIVING_X = 100;
    public static final double RECEIVING_Y = 100;

    public static final double SORTING_X = 450;
    public static final double SORTING_Y = 100;

    public static final double STORAGE_X = 100;
    public static final double STORAGE_Y = 350;

    public static final double DISPATCH_X = 450;
    public static final double DISPATCH_Y = 350;

    public static final double ROBOT_SPEED = 2.0; // pixels per tick (modified by speed multiplier)

    // Service times per station (ms)
    public static final long RECEIVING_SERVICE_MS = 0; // Instant arrival
    public static final long SORTING_SERVICE_MS_MIN = 1000; // 1 second
    public static final long SORTING_SERVICE_MS_MAX = 2000; // 2 seconds
    public static final long STORAGE_SERVICE_MS = 0; // Instant storage - items are immediately available in color queues
    // Dispatch should clear items immediately; cap service at 1 second
    public static final long DISPATCH_SERVICE_MS_MIN = 0; // Instant dispatch
    public static final long DISPATCH_SERVICE_MS_MAX = 1000; // Max 1 second to finish dispatch

    // Capacity per station (queue slots)
    public static final int RECEIVING_CAPACITY = 100;
    public static final int SORTING_CAPACITY = 50;
    public static final int DISPATCH_CAPACITY = 20; // Higher throughput at dispatch dock
    // Note: Storage has no capacity limits
}
