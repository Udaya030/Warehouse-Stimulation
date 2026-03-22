package org.example.model.robot;

import org.example.model.item.Item;

public class Robot {

    private final int id;

    private double x;
    private double y;

    private double targetX;
    private double targetY;

    private String nextStation;
    private RobotState state;

    private Item carryingItem;
    private long busyTimeMs = 0;

    public Robot(int id) {
        this.id = id;
        this.state = RobotState.IDLE;
    }

    public int getId() {
        return id;
    }

    // POSITION
    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    // TARGET
    public double getTargetX() {
        return targetX;
    }

    public double getTargetY() {
        return targetY;
    }

    public void setTarget(double tx, double ty) {
        this.targetX = tx;
        this.targetY = ty;
        this.state = RobotState.MOVING;
    }

    // STATE
    public RobotState getState() {
        return state;
    }

    public void setState(RobotState state) {
        this.state = state;
    }

    // ITEM HANDLING
    public boolean isCarryingItem() {
        return carryingItem != null;
    }

    public Item getCarryingItem() {
        return carryingItem;
    }

    public void setCarryingItem(Item item) {
        this.carryingItem = item;
    }

    public void setCarryingItem(boolean carrying) {
        if (!carrying) {
            this.carryingItem = null;
        }
    }

    // NEXT STATION
    public String getNextStation() {
        return nextStation;
    }

    public void setNextStation(String nextStation) {
        this.nextStation = nextStation;
    }

    // UTILIZATION
    public long getBusyTimeMs() {
        return busyTimeMs;
    }

    public void addBusyTime(long deltaMs) {
        this.busyTimeMs += deltaMs;
    }
}
