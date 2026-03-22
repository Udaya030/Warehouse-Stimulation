package org.example.model.simulation;

public class SimulationMetrics {
    public double robotUtilizationPct;
    public double receivingUtilizationPct;
    public double sortingUtilizationPct;
    public double storageUtilizationPct;
    public double dispatchUtilizationPct;

    public double avgReceivingQueue;
    public double avgSortingQueue;
    public double avgStorageQueue;
    public double avgDispatchQueue;

    public double throughputPerMinute;
    public double avgTimeInSystemMs;

    public int itemsArrived;
    public int itemsProcessed;
    public double speedMultiplier;
}
