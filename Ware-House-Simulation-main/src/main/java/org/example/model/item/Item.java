package org.example.model.item;

public class Item {

    public enum ItemType {
        RED, BLUE, GREEN
    }

    private final int id;
    private long arrivalTime;
    private String currentStation;
    private ItemType type;

    public Item(int id, long arrivalTime) {
        this.id = id;
        this.arrivalTime = arrivalTime;
        this.currentStation = "Receiving";
        this.type = null; // Type will be assigned at Sorting station
    }

    public Item(int id, long arrivalTime, ItemType type) {
        this.id = id;
        this.arrivalTime = arrivalTime;
        this.currentStation = "Receiving";
        this.type = type;
    }

    public int getId() {
        return id;
    }

    public long getArrivalTime() {
        return arrivalTime;
    }

    public String getCurrentStation() {
        return currentStation;
    }

    public void setCurrentStation(String station) {
        this.currentStation = station;
    }

    public ItemType getType() {
        return type;
    }

    public void setType(ItemType type) {
        this.type = type;
    }
}
