package org.example.controller;

import org.example.model.item.Item;
import org.example.model.robot.Robot;
import org.example.model.robot.RobotState;
import org.example.model.station.Station;
import org.example.model.station.StorageStation;
import org.example.model.utils.Constants;

public class TaskController {

    private final Station receiving;
    private final Station sorting;
    private final StorageStation storage;
    private final Station dispatch;

    public TaskController() {
        this.receiving = new Station("Receiving");
        this.sorting = new Station("Sorting");
        this.storage = new StorageStation();
        this.dispatch = new Station("Dispatch");

        receiving.setServiceTimeMs(Constants.RECEIVING_SERVICE_MS);
        receiving.setCapacity(Constants.RECEIVING_CAPACITY);
        // Receiving's limit counts queued, processed, and in-service items to enforce hard cap
        receiving.setIncludeProcessedQueueInCapacity(true);
        receiving.setIncludeProcessingItemInCapacity(true);
        // Sorting service time will be randomized per item (1-2 seconds)
        sorting.setServiceTimeMs((Constants.SORTING_SERVICE_MS_MIN + Constants.SORTING_SERVICE_MS_MAX) / 2);
        sorting.setCapacity(Constants.SORTING_CAPACITY);
        storage.setServiceTimeMs(Constants.STORAGE_SERVICE_MS);
        // Storage has no capacity limits - items can be stored indefinitely
        // Only Receiving has a capacity limit of 100
        // Dispatch service time will be randomized per item (0-1 seconds for fast clearance)
        dispatch.setServiceTimeMs((Constants.DISPATCH_SERVICE_MS_MIN + Constants.DISPATCH_SERVICE_MS_MAX) / 2);
        dispatch.setCapacity(Constants.DISPATCH_CAPACITY);
    }

    public Station getReceiving() { return receiving; }
    public Station getSorting() { return sorting; }
    public Station getStorage() { return storage; }
    public Station getDispatch() { return dispatch; }

    public void addNewItem(Item item) {
        receiving.enqueue(item);
    }

    public void resetQueues() {
        receiving.getQueue().clear();
        receiving.getProcessedQueue().clear();
        receiving.getWaitingRobots().clear();
        sorting.getQueue().clear();
        sorting.getProcessedQueue().clear();
        sorting.getWaitingRobots().clear();
        storage.clearAllQueues();
        storage.getProcessedQueue().clear();
        storage.getWaitingRobots().clear();
        dispatch.getQueue().clear();
        dispatch.getProcessedQueue().clear();
        dispatch.getWaitingRobots().clear();

        receiving.resetBusyTime();
        sorting.resetBusyTime();
        storage.resetBusyTime();
        dispatch.resetBusyTime();

        receiving.setProcessingItem(null);
        sorting.setProcessingItem(null);
        storage.setProcessingItem(null);
        dispatch.setProcessingItem(null);
    }

    /**
     * Handle a robot arriving at its next station.
     * @return Station that received the item (for scheduling service), or null if none.
     */
    public Station onRobotArrived(Robot robot) {
        if (robot.getNextStation() == null) {
            robot.setCarryingItem(false);
            robot.setState(RobotState.IDLE);
            return null;
        }

        Station targetStation = null;
        String nextStation = robot.getNextStation();

        targetStation = switch (nextStation) {
            case "RECEIVING" -> receiving;
            case "SORTING" -> sorting;
            case "STORAGE" -> storage;
            case "DISPATCH" -> dispatch;
            default -> null;
        };

        if (targetStation == null) {
            robot.setNextStation(null);
            robot.setCarryingItem(false);
            robot.setState(RobotState.IDLE);
            return null;
        }

        // Special handling for Receiving: robot picks up item (robot is NOT carrying anything yet)
        if (targetStation.getName().equals("Receiving")) {
            // Robot picks up item from Receiving's processed queue
            Item itemToPickup = receiving.pollProcessed();
            if (itemToPickup == null && !receiving.getQueue().isEmpty()) {
                // If processed queue is empty but queue has items, service might not have run yet
                // Since Receiving is instant (0ms), try to trigger service or get directly
                itemToPickup = receiving.dequeue();
                if (itemToPickup != null) {
                    // Immediately process it (Receiving is instant)
                    receiving.addProcessed(itemToPickup);
                    itemToPickup = receiving.pollProcessed();
                }
            }
            
            if (itemToPickup != null) {
                // Robot picks up item and immediately goes to Sorting
                robot.setCarryingItem(itemToPickup);
                robot.setNextStation("SORTING");
                robot.setTarget(Constants.SORTING_X, Constants.SORTING_Y);
                robot.setState(RobotState.MOVING);
                itemToPickup.setCurrentStation("Receiving");
                System.out.println("[TaskController] Robot " + robot.getId() + " picked up item " + itemToPickup.getId() + " from Receiving, going to Sorting");
                return null; // No service needed, robot is already moving
            } else {
                // No item available, robot becomes idle and will check again
                robot.setNextStation(null);
                robot.setCarryingItem(false);
                robot.setState(RobotState.IDLE);
                return null;
            }
        }

        // Storage pickup: robot arrives empty, grab item and head to Dispatch
        if (targetStation.getName().equals("Storage") && targetStation instanceof StorageStation && robot.getCarryingItem() == null) {
            StorageStation storageStation = (StorageStation) targetStation;
            Item itemToPickup = storageStation.dequeue();
            if (itemToPickup == null) {
                robot.setNextStation(null);
                robot.setState(RobotState.IDLE);
                return null;
            }

            itemToPickup.setCurrentStation("Storage");
            robot.setCarryingItem(itemToPickup);
            robot.setNextStation("DISPATCH");
            robot.setTarget(Constants.DISPATCH_X, Constants.DISPATCH_Y);
            robot.setState(RobotState.MOVING);
            System.out.println("[TaskController] Robot " + robot.getId() + " picked up item " + itemToPickup.getId() + " from Storage, going to Dispatch");
            return null;
        }

        // For other stations: robot delivers item (robot MUST be carrying an item)
        Item carried = robot.getCarryingItem();
        if (carried == null) {
            // Robot arrived at station but has no item - this shouldn't happen, but handle gracefully
            System.out.println("[TaskController] Warning: Robot " + robot.getId() + " arrived at " + targetStation.getName() + " without an item");
            robot.setNextStation(null);
            robot.setCarryingItem(false);
            robot.setState(RobotState.IDLE);
            return null;
        }

        // Robot delivers item to station
        carried.setCurrentStation(targetStation.getName());
        boolean enqueued = targetStation.enqueue(carried);
        if (!enqueued) {
            // Keep item with robot and retry later; do not drop
            System.out.println("[TaskController] " + targetStation.getName() + " full; robot " + robot.getId() + " holding item " + carried.getId() + " for retry");
            robot.setNextStation(targetStation.getName().toUpperCase());
            // Reset target to the station location so retry uses a valid destination
            switch (targetStation.getName()) {
                case "Dispatch" -> robot.setTarget(Constants.DISPATCH_X, Constants.DISPATCH_Y);
                case "Sorting" -> robot.setTarget(Constants.SORTING_X, Constants.SORTING_Y);
                case "Receiving" -> robot.setTarget(Constants.RECEIVING_X, Constants.RECEIVING_Y);
                case "Storage" -> robot.setTarget(Constants.STORAGE_X, Constants.STORAGE_Y);
            }
            robot.setState(RobotState.IDLE);
            return null;
        }
        System.out.println("[TaskController] Robot " + robot.getId() + " delivered item " + carried.getId() + " to " + targetStation.getName());
        
        // For Storage, items are stored directly in color queues - no service needed
        // For other stations, robot waits while service processes the item
        if (targetStation.getName().equals("Storage") && targetStation instanceof StorageStation) {
            // Storage: item is already stored in color queue, robot is immediately free
            robot.setNextStation(null);
            robot.setCarryingItem(false);
            robot.setState(RobotState.IDLE);
            System.out.println("[TaskController] Item " + carried.getId() + " stored in Storage, robot " + robot.getId() + " is free");
            return null; // No service needed
        }
        
        // Robot waits at station while service is processing
        robot.setNextStation(null);
        robot.setCarryingItem(false);
        robot.setState(RobotState.WORKING);
        targetStation.addWaitingRobot(robot);

        return targetStation; // Return station so service can be scheduled
    }
}
