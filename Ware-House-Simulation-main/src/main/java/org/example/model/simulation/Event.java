package org.example.model.simulation;

import org.example.model.item.Item;
import org.example.model.robot.Robot;
import org.example.model.station.Station;

public class Event implements Comparable<Event> {

    public enum EventType {
        ITEM_ARRIVAL,
        SERVICE_START,
        SERVICE_END,
        ROBOT_MOVE
    }

    private final long time;
    private final EventType type;

    private Item item;
    private Robot robot;
    private Station station;

    public Event(long time, EventType type) {
        this.time = time;
        this.type = type;
    }

    // Setters for attaching objects
    public Event withItem(Item item) {
        this.item = item; return this;
    }

    public Event withRobot(Robot robot) {
        this.robot = robot; return this;
    }

    public Event withStation(Station station) {
        this.station = station; return this;
    }

    // Getters
    public long getTime() { return time; }
    public EventType getType() { return type; }
    public Item getItem() { return item; }
    public Robot getRobot() { return robot; }
    public Station getStation() { return station; }

    @Override
    public int compareTo(Event other) {
        return Long.compare(this.time, other.time);
    }
}
