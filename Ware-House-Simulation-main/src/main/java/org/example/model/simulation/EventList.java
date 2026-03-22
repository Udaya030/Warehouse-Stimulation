package org.example.model.simulation;

import java.util.PriorityQueue;

public class EventList {

    private final PriorityQueue<Event> queue = new PriorityQueue<>();

    public void add(Event event) {
        queue.add(event);
    }

    public Event next() {
        return queue.poll();
    }

    public Event peek() {
        return queue.peek();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }

    // -----------------------------
    // REQUIRED by SimulationEngine
    // -----------------------------
    public void clear() {
        queue.clear();
    }
}
