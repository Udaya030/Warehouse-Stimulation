package org.example.view;

import javafx.geometry.Insets;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.model.simulation.SimulationMetrics;
import java.time.Duration;

public class Dashboard {

    private final VBox panel;

    private Label lblRobots;
    private Label lblTrucks;
    private Label lblSpeed;
    private Label lblStatus;

    private Label lblReceivingQueue;
    private Label lblSortingQueue;
    private Label lblStorageQueue;
    private Label lblDispatchQueue;

    private Label lblItemsArrived;
    private Label lblItemsProcessed;
    private Label lblItemsDispatched;

    private Label lblThroughput;
    private Label lblAvgTime;
    private Label lblRobotUtilization;
    private Label lblStationUtilization;
    private Label lblSimTime;

    private PieChart storagePie;
    private PieChart.Data pieProcessingData;
    private PieChart.Data pieInStorageData;
    private PieChart.Data pieDispatchedData;

    private BarChart<String, Number> flowChart;
    private XYChart.Data<String, Number> inflowData;
    private XYChart.Data<String, Number> outflowData;
    private XYChart.Data<String, Number> inventoryData;

    private int itemsArrivedCount;
    private int itemsProcessedCount;
    private int itemsDispatchedCount;

    public Dashboard() {
        panel = new VBox(14);
        panel.setPadding(new Insets(16));
        panel.setStyle("-fx-background-color: linear-gradient(to bottom, #f5f7fb 0%, #e8ecf4 100%);"
                + "-fx-border-color: #d1d7e0; -fx-border-radius: 10; -fx-background-radius: 10;");
        panel.setPrefWidth(380);

        Label title = new Label("Simulation Dashboard");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #1f2a44;");

        lblRobots = new Label("Robots: 0");
        lblTrucks = new Label("Trucks: 0");
        lblSpeed = new Label("Speed: 1x");
        lblStatus = new Label("Status: Stopped");
        VBox systemBox = new VBox(6, lblRobots, lblTrucks, lblSpeed, lblStatus);
        systemBox.setStyle("-fx-background-color: #ffffff; -fx-padding: 10; -fx-background-radius: 8; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 8,0,0,2);");

        lblReceivingQueue = new Label("Receiving Queue: 0");
        lblSortingQueue = new Label("Sorting Queue: 0");
        lblStorageQueue = new Label("Storage Queue: 0");
        lblDispatchQueue = new Label("Dispatch Queue: 0");
        VBox queuesBox = new VBox(6,
                new Label("Queues"),
                lblReceivingQueue,
                lblSortingQueue,
                lblStorageQueue,
                lblDispatchQueue
        );
        queuesBox.setStyle("-fx-background-color: #ffffff; -fx-padding: 10; -fx-background-radius: 8; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 8,0,0,2);");

        lblItemsArrived = new Label("Items Arrived: 0");
        lblItemsProcessed = new Label("Items Processed: 0");
        lblItemsDispatched = new Label("Items Dispatched: 0");
        VBox itemsBox = new VBox(6,
                new Label("Items"),
                lblItemsArrived,
                lblItemsProcessed,
                lblItemsDispatched
        );
        itemsBox.setStyle("-fx-background-color: #ffffff; -fx-padding: 10; -fx-background-radius: 8; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 8,0,0,2);");

        lblThroughput = new Label("Throughput: 0 items/min");
        lblAvgTime = new Label("Avg Time: 0 ms");
        lblRobotUtilization = new Label("Robot Util: 0%");
        lblStationUtilization = new Label("Stations Util: R0% / So0% / St0% / D0%");
        lblSimTime = new Label("Sim Time: 00:00:00");
        lblSimTime.setStyle("-fx-font-family: 'Consolas', 'Courier New', monospace;"
                + "-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0ff;"
                + "-fx-background-color: #0b1727; -fx-padding: 6 10;"
                + "-fx-background-radius: 8; -fx-border-color: #123; -fx-border-radius: 8;");
        VBox metricsBox = new VBox(6,
                new Label("Performance"),
                lblThroughput,
                lblAvgTime,
                lblRobotUtilization,
                lblStationUtilization,
                lblSimTime
        );
        metricsBox.setStyle("-fx-background-color: #ffffff; -fx-padding: 10; -fx-background-radius: 8; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 8,0,0,2);");

        HBox summaryRow = new HBox(12, systemBox, queuesBox);
        HBox statsRow = new HBox(12, itemsBox, metricsBox);

        buildCharts();

        panel.getChildren().addAll(
                title,
                summaryRow,
                statsRow,
                new Label("Flow & Inventory"),
                chartsRow()
        );

        refreshCharts();
    }

    public VBox getPanel() {
        return panel;
    }

    public void setRobots(int value) { lblRobots.setText("Robots: " + value); }
    public void setTrucks(int value) { lblTrucks.setText("Trucks: " + value); }
    public void setSpeed(double value) { lblSpeed.setText("Speed: " + value + "x"); }
    public void setStatus(String status) { lblStatus.setText("Status: " + status); }

    public void setReceivingQueue(int size) { lblReceivingQueue.setText("Receiving Queue: " + size); }
    public void setSortingQueue(int size) { lblSortingQueue.setText("Sorting Queue: " + size); }
    public void setStorageQueue(int size) { lblStorageQueue.setText("Storage Queue: " + size); }
    public void setDispatchQueue(int size) { lblDispatchQueue.setText("Dispatch Queue: " + size); }

    public void setItemsArrived(int count) {
        itemsArrivedCount = count;
        lblItemsArrived.setText("Items Arrived: " + count);
        refreshCharts();
    }
    public void setItemsProcessed(int count) {
        itemsProcessedCount = count;
        lblItemsProcessed.setText("Items Processed: " + count);
        refreshCharts();
    }
    public void setItemsDispatched(int count) {
        itemsDispatchedCount = count;
        lblItemsDispatched.setText("Items Dispatched: " + count);
        refreshCharts();
    }

    public void setMetrics(SimulationMetrics m) {
        lblThroughput.setText(String.format("Throughput: %.1f items/min", m.throughputPerMinute));
        lblAvgTime.setText(String.format("Avg Time: %.1f ms", m.avgTimeInSystemMs));
        lblRobotUtilization.setText(String.format("Robot Util: %.1f%%", m.robotUtilizationPct));
        lblStationUtilization.setText(String.format(
                "Stations Util: R%.1f%% / So%.1f%% / St%.1f%% / D%.1f%%",
                m.receivingUtilizationPct,
                m.sortingUtilizationPct,
                m.storageUtilizationPct,
                m.dispatchUtilizationPct
        ));
    }

    public void setSimulationTimeMillis(long millis) {
        long clamped = Math.max(0, millis);
        Duration d = Duration.ofMillis(clamped);
        long hours = d.toHours();
        long minutes = (d.toMinutes()) % 60;
        long seconds = d.getSeconds() % 60;
        lblSimTime.setText(String.format("Sim Time: %02d:%02d:%02d", hours, minutes, seconds));
    }

    private void buildCharts() {
        pieProcessingData = new PieChart.Data("Processing", 0);
        pieInStorageData = new PieChart.Data("In Storage", 0);
        pieDispatchedData = new PieChart.Data("Dispatched", 0);

        storagePie = new PieChart();
        storagePie.setTitle("Inventory Snapshot");
        storagePie.setLegendVisible(true);
        storagePie.setClockwise(true);
        storagePie.setLabelsVisible(true);
        storagePie.getData().setAll(pieProcessingData, pieInStorageData, pieDispatchedData);
        storagePie.setStyle("-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 8,0,0,2);");

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Items");
        flowChart = new BarChart<>(xAxis, yAxis);
        flowChart.setTitle("Inflow vs Outflow");
        flowChart.setLegendVisible(false);
        flowChart.setCategoryGap(18);
        flowChart.setBarGap(6);
        flowChart.setAnimated(false);
        flowChart.setStyle("-fx-background-color: transparent; -fx-padding: 6; -fx-background-radius: 8; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 8,0,0,2);");

        inflowData = new XYChart.Data<>("Inflow", 0);
        outflowData = new XYChart.Data<>("Outflow", 0);
        inventoryData = new XYChart.Data<>("In Storage", 0);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.getData().addAll(inflowData, outflowData, inventoryData);
        flowChart.getData().add(series);
        HBox.setHgrow(flowChart, Priority.ALWAYS);
    }

    private HBox chartsRow() {
        HBox row = new HBox(12, flowChart, storagePie);
        HBox.setHgrow(storagePie, Priority.ALWAYS);
        return row;
    }

    private void refreshCharts() {
        int processing = Math.max(itemsArrivedCount - itemsProcessedCount, 0);
        int inStorage = Math.max(itemsProcessedCount - itemsDispatchedCount, 0);

        pieProcessingData.setPieValue(processing);
        pieInStorageData.setPieValue(inStorage);
        pieDispatchedData.setPieValue(itemsDispatchedCount);

        inflowData.setYValue(itemsArrivedCount);
        outflowData.setYValue(itemsDispatchedCount);
        inventoryData.setYValue(inStorage);
    }
}
