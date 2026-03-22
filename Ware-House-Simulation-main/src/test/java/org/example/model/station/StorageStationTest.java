package org.example.model.station;

import org.example.model.item.Item;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StorageStationTest {

    @Test
    void enqueueRoutesItemsByTypeToDedicatedQueues() {
        StorageStation storage = new StorageStation();
        storage.enqueue(new Item(1, 0, Item.ItemType.RED));
        storage.enqueue(new Item(2, 0, Item.ItemType.BLUE));
        storage.enqueue(new Item(3, 0, Item.ItemType.GREEN));

        assertEquals(1, storage.getStorageRed().size());
        assertEquals(1, storage.getStorageBlue().size());
        assertEquals(1, storage.getStorageGreen().size());
        assertEquals(3, storage.getTotalQueueSize());
    }

    @Test
    void dequeueUsesRoundRobinAcrossNonEmptyQueues() {
        StorageStation storage = new StorageStation();
        Item red1 = new Item(1, 0, Item.ItemType.RED);
        Item red2 = new Item(2, 0, Item.ItemType.RED);
        Item blue1 = new Item(3, 0, Item.ItemType.BLUE);
        Item green1 = new Item(4, 0, Item.ItemType.GREEN);

        storage.enqueue(red1);
        storage.enqueue(red2);
        storage.enqueue(blue1);
        storage.enqueue(green1);

        assertSame(red1, storage.dequeue(), "Should start with red queue");
        assertSame(blue1, storage.dequeue(), "Then move to blue queue");
        assertSame(green1, storage.dequeue(), "Then move to green queue");
        assertSame(red2, storage.dequeue(), "Round-robin returns to red");
        assertNull(storage.dequeue(), "All queues should now be empty");
    }

    @Test
    void combinedQueueViewReflectsSizesAndClear() {
        StorageStation storage = new StorageStation();
        storage.enqueue(new Item(1, 0, Item.ItemType.RED));
        storage.enqueue(new Item(2, 0, Item.ItemType.BLUE));

        assertEquals(2, storage.getQueue().size(), "Combined view size should reflect all queues");
        assertFalse(storage.getQueue().isEmpty());

        storage.getQueue().clear();

        assertEquals(0, storage.getTotalQueueSize());
        assertTrue(storage.getQueue().isEmpty());
        assertEquals(0, storage.getStorageRed().size());
        assertEquals(0, storage.getStorageBlue().size());
        assertEquals(0, storage.getStorageGreen().size());
    }
}
