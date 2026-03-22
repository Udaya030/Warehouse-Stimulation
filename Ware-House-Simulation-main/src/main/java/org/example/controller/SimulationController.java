package org.example.controller;

import org.example.model.item.Item;
import org.example.model.robot.Robot;
import org.example.model.robot.RobotState;
import org.example.model.simulation.SimulationEngine;
import org.example.model.simulation.SimulationMetrics;
import org.example.model.station.Station;
import org.example.model.station.StorageStation;
import org.example.model.utils.Constants;
import org.example.view.Dashboard;
import org.example.view.GridRenderer;

import java.util.ArrayList;
import java.util.List;

public class SimulationController {

    private final SimulationEngine engine;
    private final List<Robot> robots;
    private int truckCount = 0;
    private boolean dispatchUnlocked = false;
    private static final int MAX_ROBOTS = 10;
    // Keep at least one item in storage to avoid showing empty shelves unless we truly run out
    private static final int MIN_STORAGE_BUFFER = 1;

    private Dashboard dashboard;
    private GridRenderer gridRenderer;


    public SimulationController() {
        this.engine = new SimulationEngine();
        this.robots = new ArrayList<>();
        engine.setController(this);
    }

    public void setDashboard(Dashboard dashboard) {
        this.dashboard = dashboard;
    }

    public void setGridRenderer(GridRenderer gridRenderer) {
        this.gridRenderer = gridRenderer;
        if (gridRenderer != null) {
            gridRenderer.setDataSources(engine.getTaskController(), robots);
        }
    }

    public GridRenderer getGridRenderer() {
        return gridRenderer;
    }

    /**
     * Called when a new item is created so the visual can show the inbound animation.
     */
    public void onReceivingItemArrived() {
        if (gridRenderer != null) {
            gridRenderer.showIncomingItem();
        }
    }


    // -------------------
    // Robot Count Updating
    // -------------------
    public int getRobotCount() {
        return robots.size();
    }

    public void incrementRobots() {
        updateRobotCount(robots.size() + 1);
    }

    public void decrementRobots() {
        updateRobotCount(robots.size() - 1);
    }

    public void updateRobotCount(int newCount) {
        newCount = Math.min(newCount, MAX_ROBOTS);
        // Ensure minimum 3 robots
        newCount = Math.max(newCount, 3);
        int oldCount = robots.size();

        if (newCount > oldCount) {
            for (int i = oldCount + 1; i <= newCount; i++) {
                Robot robot = new Robot(i);

                double startX = Constants.RECEIVING_X;
                double startY = Constants.RECEIVING_Y + 50 + (i * 12);

                robot.setPosition(startX, startY);
                robots.add(robot);

                if (gridRenderer != null && gridRenderer.getRobotRenderer() != null) {
                    gridRenderer.getRobotRenderer().initializeRobot(i, startX, startY);
                }
            }
            System.out.println("[Controller] Robots increased from " + oldCount + " to " + newCount);
        } else if (newCount < oldCount && newCount >= 3) {
            // Only decrease if newCount is at least 3
            while (robots.size() > newCount) {
                robots.remove(robots.size() - 1);
            }
            System.out.println("[Controller] Robots decreased from " + oldCount + " to " + newCount);
        } else if (newCount < 3) {
            System.out.println("[Controller] Cannot decrease robots below minimum of 3. Current: " + oldCount);
        } else {
            System.out.println("[Controller] Robot count unchanged.");
        }

        if (dashboard != null) {
            dashboard.setRobots(robots.size());
        }
    }

    // -------------------
    // Truck Count Updating
    // -------------------
    private void updateTruckCount(int newCount) {

        if (newCount != truckCount) {
            System.out.println("[Controller] Trucks changed: " + truckCount + " -> " + newCount);
            truckCount = newCount;
        } else {
            System.out.println("[Controller] Truck count unchanged.");
        }

        if (dashboard != null) {
            dashboard.setTrucks(truckCount);
        }
    }

    // -------------------
    // Start Simulation
    // -------------------
    public void startSimulation(String robotInput, String truckInput) {
        int newRobotCount = Math.max(3, Math.min(parseInteger(robotInput, 3), MAX_ROBOTS));
        int newTruckCount = parseInteger(truckInput, 1);

        // If paused, just resume without rebuilding robots/queues
        if (engine.isPaused()) {
            System.out.println("[Controller] Resuming simulation...");
            engine.start();
            if (dashboard != null) {
                dashboard.setStatus("Running");
                dashboard.setSpeed(engine.getSpeedMultiplier());
            }
            return;
        }

        if (engine.isRunning()) {
            updateRobotCount(newRobotCount);
            updateTruckCount(newTruckCount);
            return;
        }

        System.out.println("[Controller] Starting simulation...");
        createRobots(newRobotCount);
        truckCount = newTruckCount;
        dispatchUnlocked = false;

        engine.setRobotController(new RobotController(robots));
        engine.start();

        if (dashboard != null) {
            dashboard.setStatus("Running");
            dashboard.setRobots(robots.size()); // Always show actual robot count
            dashboard.setTrucks(truckCount);
            dashboard.setSpeed(engine.getSpeedMultiplier());
        }
    }

    // -------------------
    // Pause Simulation
    // -------------------
    public void pauseSimulation() {
        System.out.println("[Controller] Pausing simulation...");
        engine.pause();

        if (dashboard != null) {
            dashboard.setStatus("Paused");
        }
    }

    // -------------------
    // Stop Simulation
    // -------------------
    public void stopSimulation() {
        System.out.println("[Controller] Stopping simulation...");
        long runtimeMs = engine.getSimulationTimeMs();
        SimulationMetrics metrics = engine.getLatestMetrics();
        engine.stop();
        dispatchUnlocked = false;

        if (dashboard != null) {
            dashboard.setStatus("Stopped");
            dashboard.setSpeed(1.0);
            dashboard.setReceivingQueue(0);
            dashboard.setSortingQueue(0);
            dashboard.setStorageQueue(0);
            dashboard.setDispatchQueue(0);
            dashboard.setSimulationTimeMillis(0);
        }

        if (runtimeMs > 0 && metrics != null) {
            engine.logSimulationRunSummary(metrics, runtimeMs);
        }

        // Reset robots back to Receiving so next start begins fresh
        createRobots(robots.size());
    }

    // -------------------
    // Speed Up Simulation
    // -------------------
    public void speedUpSimulation() {
        System.out.println("[Controller] Speeding up...");
        engine.speedUp();

        if (dashboard != null) {
            dashboard.setSpeed(engine.getSpeedMultiplier());
        }
    }

    // -------------------
    // Slow Down Simulation
    // -------------------
    public void slowDownSimulation() {
        System.out.println("[Controller] Slowing down...");
        engine.speedDown();

        if (dashboard != null) {
            dashboard.setSpeed(engine.getSpeedMultiplier());
        }
    }

    // -------------------
    // Robot Initialization
    // -------------------
    private void createRobots(int count) {
        count = Math.min(count, MAX_ROBOTS);
        // Ensure minimum 3 robots
        count = Math.max(count, 3);
        robots.clear();

        double startX = Constants.RECEIVING_X;
        double startY = Constants.RECEIVING_Y + 50;

        for (int i = 1; i <= count; i++) {
            Robot robot = new Robot(i);
            double startPosY = startY + (i * 12);

            robot.setPosition(startX, startPosY);
            robots.add(robot);

            if (gridRenderer != null && gridRenderer.getRobotRenderer() != null) {
                gridRenderer.getRobotRenderer()
                        .initializeRobot(i, startX, startPosY);  // small spacing
            }
        }

        System.out.println("[Controller] Robots created: " + robots.size() + " (minimum 3 enforced)");

        if (dashboard != null) {
            dashboard.setRobots(robots.size());
        }
    }

    public void updateQueues() {
        if (dashboard == null) return;

        TaskController taskController = engine.getTaskController();
        int receivingQueueSize = taskController.getReceiving().getQueue().size();
        int receivingReadySize = taskController.getReceiving().getProcessedQueue().size();
        int receivingTotal = receivingQueueSize + receivingReadySize;
        
        dashboard.setReceivingQueue(receivingTotal);
        dashboard.setSortingQueue(taskController.getSorting().getQueue().size());
        
        // Storage has separate queues - show total size
        Station storage = taskController.getStorage();
        if (storage instanceof StorageStation) {
            StorageStation storageStation = (StorageStation) storage;
            dashboard.setStorageQueue(storageStation.getStorageRed().size() + 
                                     storageStation.getStorageBlue().size() + 
                                     storageStation.getStorageGreen().size());
        } else {
            dashboard.setStorageQueue(storage.getQueue().size());
        }
        
        dashboard.setDispatchQueue(taskController.getDispatch().getQueue().size());
        
        // Dynamic robot scaling: Gradually increase robots as Receiving queue grows
        int desiredRobotCount = Math.min(MAX_ROBOTS, Math.max(3, (receivingQueueSize / 3) + 1));
        
        // Ensure minimum 3 robots
        while (robots.size() < 3 && robots.size() < MAX_ROBOTS) {
            addAutoRobot();
        }
        
        // Add robots gradually as queue grows (one at a time)
        if (desiredRobotCount > robots.size() && robots.size() < MAX_ROBOTS) {
            addAutoRobot();
        }
    }

    public void updateItemsArrived(int count) {
        if (dashboard != null) {
            dashboard.setItemsArrived(count);
        }
    }

    public void updateItemsProcessed(int count) {
        if (dashboard != null) {
            dashboard.setItemsProcessed(count);
            dashboard.setItemsDispatched(count); // Dispatched count is same as processed
        }
    }

    public void updateMetrics(SimulationMetrics metrics) {
        if (dashboard != null) {
            dashboard.setMetrics(metrics);
        }
    }

    public void updateSimTime(long millis) {
        if (dashboard != null) {
            dashboard.setSimulationTimeMillis(millis);
        }
    }

    public void addAutoRobot() {
        if (robots.size() >= MAX_ROBOTS) {
            System.out.println("[Controller] Auto-add skipped; max robots (" + MAX_ROBOTS + ") reached.");
            return;
        }
        int newId = robots.size() + 1;
        Robot robot = new Robot(newId);
        double startX = Constants.RECEIVING_X;
        double startY = Constants.RECEIVING_Y + 50 + (newId * 12);
        robot.setPosition(startX, startY);
        robots.add(robot);
        if (gridRenderer != null && gridRenderer.getRobotRenderer() != null) {
            gridRenderer.getRobotRenderer().initializeRobot(newId, startX, startY);
        }
        if (dashboard != null) {
            dashboard.setRobots(robots.size());
        }
        System.out.println("[Controller] Auto-added robot #" + newId + " due to backpressure");
    }

    public void assignTasks() {
        if (robots.isEmpty()) {
            return;
        }

        // Count idle robots - early exit if all busy
        if (robots.stream().noneMatch(r -> r.getState() == RobotState.IDLE)) {
            return;
        }

        // Cache task controller reference to avoid repeated calls
        TaskController taskController = engine.getTaskController();
        Station receiving = taskController.getReceiving();
        Station sorting = taskController.getSorting();
        Station storage = taskController.getStorage();

        for (Robot robot : robots) {
            if (robot.getState() != RobotState.IDLE) {
                continue;
            }

            Item item = null;
            // If robot is already carrying an item (e.g., Dispatch was full), send it first
            if (robot.getCarryingItem() != null && robot.getNextStation() != null) {
                Station target = switch (robot.getNextStation()) {
                    case "DISPATCH" -> taskController.getDispatch();
                    case "SORTING" -> taskController.getSorting();
                    case "STORAGE" -> taskController.getStorage();
                    case "RECEIVING" -> taskController.getReceiving();
                    default -> null;
                };
                if (target != null) {
                    // If target is Dispatch and it's still full, wait instead of spamming retries
                    if (robot.getNextStation().equals("DISPATCH") && target.isFull()) {
                        continue;
                    }
                    sendRobot(robot, robot.getCarryingItem(), robot.getNextStation(), robot.getTargetX(), robot.getTargetY());
                    continue;
                } else {
                    // If the stored station name is invalid, clear and fall back to normal logic
                    robot.setCarryingItem(false);
                    robot.setNextStation(null);
                }
            }

            // Normal assignment flow
            String nextStation = null;
            double targetX = 0;
            double targetY = 0;

            // Priority 1: Sorting -> Storage
            if (!sorting.getProcessedQueue().isEmpty()) {
                item = sorting.pollProcessed();
                if (item != null) {
                    nextStation = "STORAGE";
                    targetX = Constants.STORAGE_X;
                    targetY = Constants.STORAGE_Y;
                }
            }
            // Priority 2: Storage -> Dispatch
            else if (storage instanceof StorageStation) {
                StorageStation storageStation = (StorageStation) storage;
                int totalStorageCount = storageStation.getStorageRed().size() +
                                        storageStation.getStorageBlue().size() +
                                        storageStation.getStorageGreen().size();
                if (!dispatchUnlocked && totalStorageCount > 10) {
                    dispatchUnlocked = true;
                    System.out.println("[Controller] Dispatch unlocked: storage count exceeded 10");
                }
                // Do not drain storage completely; keep a small buffer so shelves never appear empty unless truly exhausted
                if (dispatchUnlocked && totalStorageCount > MIN_STORAGE_BUFFER) {
                    // Send robot to Storage first; pickup happens on arrival so items never vanish from UI
                    nextStation = "STORAGE";
                    targetX = Constants.STORAGE_X;
                    targetY = Constants.STORAGE_Y;
                }
            }

            // Priority 3: Receiving -> Sorting
            if (nextStation == null) {
                if (!receiving.getProcessedQueue().isEmpty() || !receiving.getQueue().isEmpty()) {
                    nextStation = "RECEIVING";
                    targetX = Constants.RECEIVING_X;
                    targetY = Constants.RECEIVING_Y;
                }
            }

            // Assign task to robot if found
            if (nextStation != null) {
                if (item != null) {
                    sendRobot(robot, item, nextStation, targetX, targetY);
                } else {
                    robot.setNextStation(nextStation);
                    robot.setTarget(targetX, targetY);
                    robot.setState(RobotState.MOVING);
                }
            }
        }
    }

    private void sendRobot(Robot robot, Item item, String nextStation, double targetX, double targetY) {
        robot.setCarryingItem(item);
        robot.setNextStation(nextStation);
        robot.setTarget(targetX, targetY);
    }


    // -------------------
    // Utility
    // -------------------
    private int parseInteger(String value, int defaultVal) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return defaultVal;
        }
    }
}
