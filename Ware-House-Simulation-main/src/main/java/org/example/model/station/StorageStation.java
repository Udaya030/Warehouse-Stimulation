package org.example.model.station;

import org.example.model.item.Item;

import java.util.LinkedList;
import java.util.Queue;

public class StorageStation extends Station {

    private final Queue<Item> storageRed;
    private final Queue<Item> storageBlue;
    private final Queue<Item> storageGreen;

    // Track which queue to dequeue from next (round-robin)
    private int nextQueueIndex = 0;

    public StorageStation() {
        super("Storage");
        this.storageRed = new LinkedList<>();
        this.storageBlue = new LinkedList<>();
        this.storageGreen = new LinkedList<>();
    }

    public Queue<Item> getStorageRed() {
        return storageRed;
    }

    public Queue<Item> getStorageBlue() {
        return storageBlue;
    }

    public Queue<Item> getStorageGreen() {
        return storageGreen;
    }

    /**
     * Enqueue an item to the correct queue based on its type.
     * Items without a type will not be enqueued (should not happen in normal flow).
     * Storage has no capacity limits - items can be stored indefinitely.
     */
    @Override
    public boolean enqueue(Item item) {
        if (item == null) return false;

        Item.ItemType type = item.getType();
        if (type == null) {
            // Fallback to RED so items are never dropped because of missing classification
            System.err.println("[StorageStation] Warning: Item " + item.getId() + " has no type, defaulting to RED");
            type = Item.ItemType.RED;
            item.setType(type);
        }

        // Storage has no capacity limits - store items indefinitely
        switch (type) {
            case RED -> storageRed.add(item);
            case BLUE -> storageBlue.add(item);
            case GREEN -> storageGreen.add(item);
        }
        return true;
    }

    /**
     * Dequeue from any non-empty queue using round-robin.
     */
    @Override
    public Item dequeue() {
        // Try to dequeue starting from nextQueueIndex (round-robin)
        int totalBefore = getTotalQueueSize();
        for (int i = 0; i < 3; i++) {
            Queue<Item> queue = getQueueByIndex((nextQueueIndex + i) % 3);
            if (!queue.isEmpty()) {
                nextQueueIndex = (nextQueueIndex + i + 1) % 3;
                return queue.poll();
            }
        }
        if (totalBefore > 0) {
            // Defensive: we had items but failed to dequeue; log and attempt a full sweep
            System.err.println("[StorageStation] Warning: Expected items in storage but none dequeued. Rechecking queues.");
            for (Queue<Item> q : new Queue[]{storageRed, storageBlue, storageGreen}) {
                if (!q.isEmpty()) {
                    return q.poll();
                }
            }
        }
        return null;
    }

    /**
     * Get total size across all three queues.
     */
    public int getTotalQueueSize() {
        return storageRed.size() + storageBlue.size() + storageGreen.size();
    }

    /**
     * Check if all queues are empty.
     */
    private boolean areAllQueuesEmpty() {
        return storageRed.isEmpty() && storageBlue.isEmpty() && storageGreen.isEmpty();
    }

    /**
     * Clear all three queues.
     */
    public void clearAllQueues() {
        storageRed.clear();
        storageBlue.clear();
        storageGreen.clear();
    }

    /**
     * Get queue by index (0=RED, 1=BLUE, 2=GREEN).
     */
    private Queue<Item> getQueueByIndex(int index) {
        return switch (index) {
            case 0 -> storageRed;
            case 1 -> storageBlue;
            case 2 -> storageGreen;
            default -> storageRed;
        };
    }

    /**
     * Override getQueue() to return a combined view.
     * This maintains compatibility with existing code that expects a single queue.
     * Note: This returns a view that combines all three queues for size/isEmpty checks.
     */
    @Override
    public Queue<Item> getQueue() {
        // Return a combined view - we'll override isEmpty() and handle size via getTotalQueueSize()
        // For compatibility, we return the red queue as a fallback, but isEmpty() and size checks
        // should use the overridden methods or getTotalQueueSize()
        return new CombinedQueueView();
    }

    /**
     * Combined queue view that aggregates all three queues.
     * Used for compatibility with existing code.
     */
    private class CombinedQueueView extends LinkedList<Item> {
        @Override
        public boolean isEmpty() {
            return StorageStation.this.areAllQueuesEmpty();
        }

        @Override
        public int size() {
            return StorageStation.this.getTotalQueueSize();
        }

        @Override
        public void clear() {
            StorageStation.this.clearAllQueues();
        }
    }
}

