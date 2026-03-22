package org.example.model.simulation;

import javafx.animation.AnimationTimer;
import org.example.controller.RobotController;
import org.example.controller.SimulationController;
import org.example.controller.TaskController;
import org.example.data.DataLogger;
import org.example.data.DatabaseManager;
import org.example.model.item.Item;
import org.example.model.robot.Robot;
import org.example.model.robot.RobotState;
import org.example.model.station.Station;
import org.example.model.utils.Constants;
import org.example.view.GridRenderer;
import org.example.view.RobotRenderer;

import java.util.List;

public class SimulationEngine {

    private static final long ARRIVAL_INTERVAL_MS = 1800; // balanced arrival rate
    private static final double MAX_SPEED_MULTIPLIER = 16.0;
    private static final double MIN_SPEED_MULTIPLIER = 0.25;

    private boolean running = false;
    private boolean paused = false;
    private double speedMultiplier = 1.0;

    private int itemsArrived = 0;
    private int itemsProcessed = 0;
    private long totalTimeInSystemMs = 0;
    private long nextItemId = 0;

    private RobotController robotController;
    private final TaskController taskController;

    private long simulationTime = 0;
    private long receivingQueueArea = 0;
    private long sortingQueueArea = 0;
    private long storageQueueArea = 0;
    private long dispatchQueueArea = 0;
    private boolean receivingBlocked = false; // Tracks if Receiving is full and blocking arrivals

    private final EventList eventList;
    private AnimationTimer timer;

    private SimulationController controller;
    private DataLogger dataLogger;
    private long lastMetricsLogTime = 0;
    private static final long METRICS_LOG_INTERVAL_MS = 5000; // Log metrics every 5 seconds
    private SimulationMetrics latestMetrics;

    public void setController(SimulationController controller) {
        this.controller = controller;
    }

    public SimulationEngine() {
        this.taskController = new TaskController();
        this.eventList = new EventList();
        this.dataLogger = new DataLogger();
        setupTimer();
        
        // Initialize database connection
        try {
            DatabaseManager.getInstance().initialize();
        } catch (Exception e) {
            System.err.println("[SimulationEngine] Database initialization failed: " + e.getMessage());
            System.err.println("[SimulationEngine] Simulation will continue without database logging");
        }
    }

    public double getSpeedMultiplier() {
        return speedMultiplier;
    }

    public long getSimulationTimeMs() {
        return simulationTime;
    }

    public SimulationMetrics getLatestMetrics() {
        if (latestMetrics != null) {
            return latestMetrics;
        }
        latestMetrics = computeMetrics();
        return latestMetrics;
    }

    private void setupTimer() {
        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (running) {
                    tick();
                }
            }
        };
        timer.start();
    }

    public TaskController getTaskController() {
        return taskController;
    }

    private void tick() {
        long delta = (long) (16 * speedMultiplier); // ~60 FPS scaled
        simulationTime += delta;

        accumulateQueueAreas(delta);

        while (!eventList.isEmpty() && eventList.peek().getTime() <= simulationTime) {
            Event e = eventList.next();
            processEvent(e);
        }

        if (controller != null) {
            controller.assignTasks();
        }

        updateRobotMovement(delta);

        if (controller != null && controller.getGridRenderer() != null) {
            controller.getGridRenderer().render();
        }

        latestMetrics = computeMetrics();

        if (controller != null) {
            controller.updateQueues();
            controller.updateItemsArrived(itemsArrived);
            controller.updateItemsProcessed(itemsProcessed);
            controller.updateMetrics(latestMetrics);
            controller.updateSimTime(simulationTime);
        }

        // If Receiving was blocked but now has space (e.g., robot picked up processed item), resume arrivals
        if (receivingBlocked && !taskController.getReceiving().isFull()) {
            receivingBlocked = false;
            System.out.println("[Backpressure t=" + simulationTime + "] Receiving has space (load dropped), resuming arrivals");
            schedule(new Event(simulationTime + scaledInterval(ARRIVAL_INTERVAL_MS), Event.EventType.ITEM_ARRIVAL));
        }

        // Log metrics to database periodically
        if (simulationTime - lastMetricsLogTime >= METRICS_LOG_INTERVAL_MS) {
            logMetricsToDatabase();
            lastMetricsLogTime = simulationTime;
        }
    }

    /**
     * Log current metrics to database for reporting.
     */
    private void logMetricsToDatabase() {
        if (!dataLogger.isEnabled()) return;

        SimulationMetrics metrics = latestMetrics != null ? latestMetrics : computeMetrics();

        // Log station metrics
        dataLogger.logStationMetrics(taskController.getReceiving(), simulationTime, metrics.receivingUtilizationPct);
        dataLogger.logStationMetrics(taskController.getSorting(), simulationTime, metrics.sortingUtilizationPct);
        dataLogger.logStationMetrics(taskController.getStorage(), simulationTime, metrics.storageUtilizationPct);
        dataLogger.logStationMetrics(taskController.getDispatch(), simulationTime, metrics.dispatchUtilizationPct);

        // Log storage queue metrics (red, blue, green)
        if (taskController.getStorage() instanceof org.example.model.station.StorageStation) {
            org.example.model.station.StorageStation storage = 
                (org.example.model.station.StorageStation) taskController.getStorage();
            dataLogger.logStorageQueueMetrics(storage, simulationTime);
        }

        // Log robot metrics
        if (robotController != null) {
            for (Robot robot : robotController.getRobots()) {
                dataLogger.logRobotMetrics(robot, simulationTime);
            }
        }

        // Log simulation summary
        dataLogger.logSimulationSummary(
            simulationTime,
            itemsArrived,
            itemsProcessed,
            metrics.throughputPerMinute,
            metrics.avgTimeInSystemMs,
            metrics.robotUtilizationPct,
            taskController.getReceiving().getQueue().size(),
            taskController.getSorting().getQueue().size(),
            taskController.getStorage().getQueue().size(),
            taskController.getDispatch().getQueue().size()
        );
    }

    private void processEvent(Event e) {
        switch (e.getType()) {

            case ITEM_ARRIVAL:
                // Check if Receiving has capacity before creating item
                if (taskController.getReceiving().isFull()) {
                    // Receiving is full - apply backpressure: do NOT create item or schedule retries
                    // Next arrival will be scheduled when space frees up (SERVICE_START / SERVICE_END handlers)
                    if (!receivingBlocked) {
                        receivingBlocked = true;
                        System.out.println("[Backpressure t=" + simulationTime + "] Receiving full (capacity: " + taskController.getReceiving().getCapacity() + "), blocking item arrival.");
                    }
                    break;
                }

                // Receiving has space - create and enqueue the item
                Item newItem = new Item((int) ++nextItemId, e.getTime());
                newItem.setCurrentStation("Receiving");
                System.out.println("[Event t=" + simulationTime + "] Item " + newItem.getId() + " arrived at Receiving");
                
                // Enqueue will check capacity again, but we already checked
                boolean enqueued = taskController.getReceiving().enqueue(newItem);
                if (!enqueued) {
                    // Should not happen due to prior check, but guard against race
                    System.out.println("[Backpressure t=" + simulationTime + "] Unexpected Receiving full while enqueuing; skipping item " + newItem.getId());
                    break;
                }
                itemsArrived++;
                
                // Log item arrival to database
                dataLogger.logItemCreated(newItem, simulationTime);
                dataLogger.logItemArrival(newItem, "Receiving", simulationTime);
                
                if (controller != null) {
                    controller.updateItemsArrived(itemsArrived);
                    controller.onReceivingItemArrived();
                }

                // If arrivals were blocked, resume normal operation
                if (receivingBlocked) {
                    receivingBlocked = false;
                    System.out.println("[Backpressure t=" + simulationTime + "] Receiving has space, resuming normal arrivals");
                }

                // Schedule next arrival with normal interval - simulation runs indefinitely
                // This ensures arrivals continue forever unless Receiving is full
                schedule(new Event(e.getTime() + scaledInterval(ARRIVAL_INTERVAL_MS), Event.EventType.ITEM_ARRIVAL));

                // Receiving has 0ms service time, so immediately process the item
                scheduleServiceIfIdle(taskController.getReceiving());
                break;

            case SERVICE_START:
                Station station = e.getStation();
                if (station == null) break;
                
                // Storage doesn't need service - items are stored directly in color queues
                if (station == taskController.getStorage() && station instanceof org.example.model.station.StorageStation) {
                    station.setBusy(false);
                    System.out.println("[Event t=" + simulationTime + "] Storage service skipped - items already stored in color queues");
                    break;
                }
                
                Item itemToProcess = station.dequeue();
                if (itemToProcess == null) {
                    station.setBusy(false);
                    break;
                }
                station.markBusyStart(e.getTime());
                station.setProcessingItem(itemToProcess);
                System.out.println("[Event t=" + simulationTime + "] Service started at " + station.getName() + " for Item " + itemToProcess.getId());

                // Check if Receiving now has space (item was dequeued) - resume arrivals if blocked
                if (station == taskController.getReceiving() && receivingBlocked) {
                    if (!taskController.getReceiving().isFull()) {
                        receivingBlocked = false;
                        System.out.println("[Backpressure t=" + simulationTime + "] Receiving has space (item dequeued), resuming arrivals");
                        // Schedule next arrival immediately
                        schedule(new Event(simulationTime + scaledInterval(ARRIVAL_INTERVAL_MS), Event.EventType.ITEM_ARRIVAL));
                    }
                }

                // Calculate service time (random for Sorting and Dispatch)
                long serviceTime = getServiceTimeForStation(station);
                
                schedule(new Event(e.getTime() + scaledInterval(serviceTime), Event.EventType.SERVICE_END)
                        .withStation(station)
                        .withItem(itemToProcess));
                break;

            case SERVICE_END:
                Station endStation = e.getStation();
                if (endStation == null) break;
                Item processedItem = endStation.getProcessingItem();
                endStation.setProcessingItem(null);
                endStation.markBusyEnd(e.getTime());
                System.out.println("[Event t=" + simulationTime + "] Service ended at " + endStation.getName() + " for Item " + (processedItem != null ? processedItem.getId() : -1));

                // Assign random ItemType when item reaches Sorting station
                if (endStation == taskController.getSorting() && processedItem != null) {
                    Item.ItemType[] types = Item.ItemType.values();
                    processedItem.setType(types[(int) (Math.random() * types.length)]);
                    System.out.println("[Event t=" + simulationTime + "] Item " + processedItem.getId() + " classified as " + processedItem.getType());
                }

                // Check if Receiving now has space (service ended) - resume arrivals if blocked
                if (endStation == taskController.getReceiving() && receivingBlocked) {
                    if (!taskController.getReceiving().isFull()) {
                        receivingBlocked = false;
                        System.out.println("[Backpressure t=" + simulationTime + "] Receiving has space (service ended), resuming arrivals");
                        // Schedule next arrival immediately
                        schedule(new Event(simulationTime + scaledInterval(ARRIVAL_INTERVAL_MS), Event.EventType.ITEM_ARRIVAL));
                    }
                }

                if (endStation == taskController.getDispatch()) {
                    if (processedItem != null) {
                        itemsProcessed++;
                        long timeInSystem = simulationTime - processedItem.getArrivalTime();
                        totalTimeInSystemMs += timeInSystem;
                        
                        // Log item dispatch to database
                        dataLogger.logItemDispatch(processedItem, simulationTime, timeInSystem);
                        dataLogger.updateItemDispatch(processedItem, simulationTime, timeInSystem);
                        
                        if (controller != null) {
                            controller.updateItemsProcessed(itemsProcessed);
                        }
                        System.out.println("[Metric] Item " + processedItem.getId() + " completed in " + timeInSystem + " ms");
                    }
                } else if (processedItem != null) {
                    // For Storage, items are already in color queues after enqueue, no need for processed queue
                    // Items are immediately available for robots to pick up
                    if (endStation == taskController.getStorage() && endStation instanceof org.example.model.station.StorageStation) {
                        // Storage items are already stored in color queues, no processed queue needed
                        System.out.println("[Event t=" + simulationTime + "] Item " + processedItem.getId() + " stored at " + endStation.getName() + ", ready for pickup");
                    } else {
                        endStation.addProcessed(processedItem);
                        System.out.println("[Event t=" + simulationTime + "] Item " + processedItem.getId() + " processed at " + endStation.getName() + ", ready for pickup");
                    }
                }

                // Free all waiting robots at this station (service completed)
                // Multiple robots might be waiting if queue was long
                org.example.model.robot.Robot waitingRobot;
                int freedCount = 0;
                while ((waitingRobot = endStation.pollWaitingRobot()) != null) {
                    waitingRobot.setState(org.example.model.robot.RobotState.IDLE);
                    freedCount++;
                }
                if (freedCount > 0) {
                    System.out.println("[Event t=" + simulationTime + "] Freed " + freedCount + " robot(s) from " + endStation.getName() + " (service completed)");
                }

                scheduleServiceIfIdle(endStation);

                // Immediately assign tasks to freed robots and check for new work
                if (controller != null) {
                    controller.assignTasks();
                }

                break;

            case ROBOT_MOVE:
                System.out.println("[Event] Robot moving...");
                break;
        }
    }

    public void schedule(Event e) {
        eventList.add(e);
    }

    private void scheduleServiceIfIdle(Station station) {
        if (station == null) return;
        if (station.isBusy() || station.getProcessingItem() != null) return;
        if (station.getQueue().isEmpty()) return;

        station.setBusy(true);
        schedule(new Event(simulationTime, Event.EventType.SERVICE_START).withStation(station));
    }


    private void accumulateQueueAreas(long delta) {
        receivingQueueArea += (long) taskController.getReceiving().getQueue().size() * delta;
        sortingQueueArea += (long) taskController.getSorting().getQueue().size() * delta;
        storageQueueArea += (long) taskController.getStorage().getQueue().size() * delta;
        dispatchQueueArea += (long) taskController.getDispatch().getQueue().size() * delta;
    }

    private SimulationMetrics computeMetrics() {
        SimulationMetrics m = new SimulationMetrics();
        long simTime = Math.max(simulationTime, 1);

        long busySum = 0;
        int robotCount = 0;
        if (robotController != null) {
            List<Robot> robotList = robotController.getRobots();
            robotCount = robotList.size();
            for (Robot r : robotList) {
                busySum += r.getBusyTimeMs();
            }
        }
        m.robotUtilizationPct = robotCount == 0 ? 0 : (busySum * 100.0) / (simTime * robotCount);

        m.receivingUtilizationPct = taskController.getReceiving().getBusyTimeMs() * 100.0 / simTime;
        m.sortingUtilizationPct = taskController.getSorting().getBusyTimeMs() * 100.0 / simTime;
        m.storageUtilizationPct = taskController.getStorage().getBusyTimeMs() * 100.0 / simTime;
        m.dispatchUtilizationPct = taskController.getDispatch().getBusyTimeMs() * 100.0 / simTime;

        m.avgReceivingQueue = receivingQueueArea / (double) simTime;
        m.avgSortingQueue = sortingQueueArea / (double) simTime;
        m.avgStorageQueue = storageQueueArea / (double) simTime;
        m.avgDispatchQueue = dispatchQueueArea / (double) simTime;

        m.throughputPerMinute = (itemsProcessed * 60000.0) / simTime;
        m.avgTimeInSystemMs = itemsProcessed == 0 ? 0 : totalTimeInSystemMs / (double) itemsProcessed;

        m.itemsArrived = itemsArrived;
        m.itemsProcessed = itemsProcessed;
        m.speedMultiplier = speedMultiplier;

        return m;
    }

    public void setRobotController(RobotController rc) {
        this.robotController = rc;
    }

    public void start() {
        if (running) {
            System.out.println("[Engine] Already running.");
            return;
        }
        if (paused) {
            running = true;
            paused = false;
            System.out.println("[Engine] Resumed at time " + simulationTime);
            return;
        }
        running = true;

        System.out.println("[Engine] Started at time 0");

        eventList.clear();
        simulationTime = 0;
        itemsArrived = 0;
        itemsProcessed = 0;
        totalTimeInSystemMs = 0;
        receivingQueueArea = sortingQueueArea = storageQueueArea = dispatchQueueArea = 0;
        nextItemId = 0;
        receivingBlocked = false;
        latestMetrics = null;
        taskController.resetQueues();
        if (controller != null) {
            controller.updateItemsArrived(itemsArrived);
            controller.updateItemsProcessed(itemsProcessed);
            controller.updateSimTime(simulationTime);
        }

        schedule(new Event(simulationTime + scaledInterval(ARRIVAL_INTERVAL_MS), Event.EventType.ITEM_ARRIVAL));
    }

    public void pause() {
        if (!running) return;
        running = false;
        paused = true;
        System.out.println("[Engine] Paused at time " + simulationTime);
    }

    public void stop() {
        running = false;
        paused = false;
        speedMultiplier = 1.0;
        simulationTime = 0;
        eventList.clear();
        taskController.resetQueues();
        itemsArrived = 0;
        itemsProcessed = 0;
        totalTimeInSystemMs = 0;
        receivingQueueArea = sortingQueueArea = storageQueueArea = dispatchQueueArea = 0;
        nextItemId = 0;
        receivingBlocked = false;
        lastMetricsLogTime = 0;
        latestMetrics = null;
        if (controller != null) {
            controller.updateItemsArrived(itemsArrived);
            controller.updateItemsProcessed(itemsProcessed);
            controller.updateSimTime(simulationTime);
        }
        System.out.println("[Engine] Stopped");
    }

    public void speedUp() {
        if (!running) {
            System.out.println("[Engine] Cannot speed up while stopped.");
            return;
        }

        double newSpeed = Math.min(speedMultiplier * 2, MAX_SPEED_MULTIPLIER);
        if (newSpeed == speedMultiplier) {
            System.out.println("[Engine] Speed already at max (" + speedMultiplier + "x)");
            return;
        }
        speedMultiplier = newSpeed;
        System.out.println("[Engine] Speed: " + speedMultiplier + "x");
    }

    public void speedDown() {
        if (!running) {
            System.out.println("[Engine] Cannot slow down while stopped.");
            return;
        }

        double newSpeed = Math.max(speedMultiplier / 2.0, MIN_SPEED_MULTIPLIER);
        if (newSpeed == speedMultiplier) {
            System.out.println("[Engine] Speed already at min (" + speedMultiplier + "x)");
            return;
        }
        speedMultiplier = newSpeed;
        System.out.println("[Engine] Speed: " + speedMultiplier + "x");
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isPaused() {
        return paused;
    }

    private void updateRobotMovement(long delta) {
        if (robotController == null) return;

        GridRenderer gridRenderer = controller != null ? controller.getGridRenderer() : null;
        RobotRenderer robotRenderer = gridRenderer != null ? gridRenderer.getRobotRenderer() : null;
        double step = Constants.ROBOT_SPEED * speedMultiplier;
        double stepSquared = step * step;

        for (Robot robot : robotController.getRobots()) {
            if (robot.getState() != RobotState.MOVING) continue;

            robot.addBusyTime(delta);
            double x = robot.getX();
            double y = robot.getY();
            double tx = robot.getTargetX();
            double ty = robot.getTargetY();

            double dx = tx - x;
            double dy = ty - y;
            double distanceSquared = dx * dx + dy * dy;

            // Use squared distance comparison to avoid sqrt calculation
            if (distanceSquared <= stepSquared || distanceSquared < 0.01) {
                robot.setPosition(tx, ty);
                Station arrivedStation = taskController.onRobotArrived(robot);

                if (arrivedStation != null) {
                    scheduleServiceIfIdle(arrivedStation);
                }

                if (robotRenderer != null) {
                    robotRenderer.setRobotPosition(robot.getId(), tx, ty);
                }
                continue;
            }

            // Calculate actual distance only when needed
            double distance = Math.sqrt(distanceSquared);
            robot.setPosition(x + (dx / distance) * step, y + (dy / distance) * step);

            if (robotRenderer != null) {
                robotRenderer.setRobotPosition(robot.getId(), robot.getX(), robot.getY());
            }
        }
    }

    private long scaledInterval(long baseMs) {
        return Math.max(1, (long) (baseMs / speedMultiplier));
    }

    public void logSimulationRun(long runtimeMs) {
        if (dataLogger != null) {
            dataLogger.logSimulationRun(runtimeMs);
        }
    }

    public void logSimulationRunSummary(SimulationMetrics metrics, long runtimeMs) {
        if (dataLogger != null && metrics != null) {
            dataLogger.logSimulationRunSummary(metrics, runtimeMs);
        }
    }

    /**
     * Get service time for a station, with randomization for Sorting and Dispatch.
     * @param station The station
     * @return Service time in milliseconds
     */
    private long getServiceTimeForStation(Station station) {
        String stationName = station.getName();
        
        if (stationName.equals("Receiving")) {
            return Constants.RECEIVING_SERVICE_MS; // Instant (0ms)
        } else if (stationName.equals("Sorting")) {
            // Random between 1-2 seconds
            long range = Constants.SORTING_SERVICE_MS_MAX - Constants.SORTING_SERVICE_MS_MIN;
            return Constants.SORTING_SERVICE_MS_MIN + (long) (Math.random() * range);
        } else if (stationName.equals("Storage")) {
            return Constants.STORAGE_SERVICE_MS; // 0.5 seconds
        } else if (stationName.equals("Dispatch")) {
            // Random between 0-1 seconds to keep robots from waiting
            long range = Constants.DISPATCH_SERVICE_MS_MAX - Constants.DISPATCH_SERVICE_MS_MIN;
            return Constants.DISPATCH_SERVICE_MS_MIN + (long) (Math.random() * range);
        }
        
        return station.getServiceTimeMs(); // Fallback to station's default
    }
}
