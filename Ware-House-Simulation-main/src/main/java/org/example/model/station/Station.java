package org.example.model.station;

import org.example.model.item.Item;
import org.example.model.robot.Robot;

import java.util.LinkedList;
import java.util.Queue;

public class Station {

    private final String name;
    private final Queue<Item> queue; // waiting items for service
    private final Queue<Item> processedQueue; // items finished processing, ready for transport
    private final Queue<Robot> waitingRobots; // robots waiting for service to complete
    private Item processingItem;
    private boolean busy = false;
    private long busySinceMs = 0;
    private long busyTimeMs = 0;
    private long serviceTimeMs = 2000; // default 2 seconds
    private int capacity = Integer.MAX_VALUE;
    // Whether capacity should count items waiting to be picked up (processed queue) and the item in service
    private boolean includeProcessedQueueInCapacity = false;
    private boolean includeProcessingItemInCapacity = false;

    public Station(String name) {
        this.name = name;
        this.queue = new LinkedList<>();
        this.processedQueue = new LinkedList<>();
        this.waitingRobots = new LinkedList<>();
    }

    public String getName() {
        return name;
    }

    public Queue<Item> getQueue() {
        return queue;
    }

    public Queue<Item> getProcessedQueue() {
        return processedQueue;
    }

    /**
     * Enqueue an item if capacity allows.
     * @return true if the item was enqueued, false if dropped due to capacity.
     */
    public boolean enqueue(Item item) {
        if (item == null) return false;
        // Check capacity before enqueueing
        if (getCurrentLoad() >= capacity) {
            System.out.println("[Station " + name + "] Queue full (capacity: " + capacity + "), cannot enqueue item " + item.getId());
            return false;
        }
        queue.add(item);
        return true;
    }

    public Item dequeue() {
        return queue.poll();
    }

    public Item pollProcessed() {
        return processedQueue.poll();
    }

    public long getServiceTimeMs() {
        return serviceTimeMs;
    }

    public void setServiceTimeMs(long ms) {
        this.serviceTimeMs = ms;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public boolean isFull() {
        return getCurrentLoad() >= capacity;
    }

    /**
     * Current items that count toward capacity.
     * By default only the waiting queue is counted, but this can include processed/processing items when enabled.
     */
    public int getCurrentLoad() {
        int load = queue.size();
        if (includeProcessedQueueInCapacity) {
            load += processedQueue.size();
        }
        if (includeProcessingItemInCapacity && processingItem != null) {
            load += 1;
        }
        return load;
    }

    public boolean isBusy() {
        return busy;
    }

    public void setBusy(boolean busy) {
        this.busy = busy;
    }

    public void markBusyStart(long now) {
        this.busy = true;
        this.busySinceMs = now;
    }

    public void markBusyEnd(long now) {
        if (busy && busySinceMs > 0) {
            busyTimeMs += (now - busySinceMs);
        }
        this.busy = false;
        this.busySinceMs = 0;
    }

    public long getBusyTimeMs() {
        return busyTimeMs;
    }

    public void resetBusyTime() {
        busyTimeMs = 0;
        busySinceMs = 0;
        busy = false;
    }

    public Item getProcessingItem() {
        return processingItem;
    }

    public void setProcessingItem(Item item) {
        this.processingItem = item;
    }

    public void addProcessed(Item item) {
        processedQueue.add(item);
    }

    public Queue<Robot> getWaitingRobots() {
        return waitingRobots;
    }

    public void addWaitingRobot(Robot robot) {
        if (robot != null) {
            waitingRobots.add(robot);
        }
    }

    public Robot pollWaitingRobot() {
        return waitingRobots.poll();
    }

    public void setIncludeProcessedQueueInCapacity(boolean includeProcessedQueueInCapacity) {
        this.includeProcessedQueueInCapacity = includeProcessedQueueInCapacity;
    }

    public void setIncludeProcessingItemInCapacity(boolean includeProcessingItemInCapacity) {
        this.includeProcessingItemInCapacity = includeProcessingItemInCapacity;
    }
}
