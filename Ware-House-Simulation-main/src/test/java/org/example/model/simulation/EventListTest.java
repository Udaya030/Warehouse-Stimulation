package org.example.model.simulation;

import org.example.model.simulation.Event.EventType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventListTest {

    @Test
    void maintainsEventsInTimeOrder() {
        EventList list = new EventList();
        Event event1 = new Event(20, EventType.ROBOT_MOVE);
        Event event2 = new Event(10, EventType.ITEM_ARRIVAL);
        Event event3 = new Event(15, EventType.SERVICE_END);

        list.add(event1);
        list.add(event2);
        list.add(event3);

        assertEquals(event2, list.peek(), "Peek should return earliest event without removal");
        assertEquals(event2, list.next());
        assertEquals(event3, list.next());
        assertEquals(event1, list.next());
        assertNull(list.next(), "Queue should be empty after consuming all events");
    }

    @Test
    void clearRemovesAllEvents() {
        EventList list = new EventList();
        list.add(new Event(5, EventType.ROBOT_MOVE));

        list.clear();

        assertTrue(list.isEmpty());
        assertNull(list.peek());
    }
}
