package org.example.model.station;

import org.example.model.item.Item;
import org.example.model.robot.Robot;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

class StationTest {

    @Test
    void enqueueRespectsCapacity() {
        Station station = new Station("Test");
        station.setCapacity(1);

        PrintStream originalOut = System.out;
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        System.setOut(new PrintStream(sink));
        try {
            station.enqueue(new Item(1, 0));
            station.enqueue(new Item(2, 0));
        } finally {
            System.setOut(originalOut);
        }

        assertEquals(1, station.getQueue().size(), "Queue should not exceed configured capacity");
    }

    @Test
    void busyTimeAccumulatesBetweenMarks() {
        Station station = new Station("Test");

        station.markBusyStart(1_000);
        station.markBusyEnd(1_500);

        station.markBusyStart(2_000);
        station.markBusyEnd(2_600);

        assertEquals(1_100, station.getBusyTimeMs(), "Busy time should accumulate over multiple intervals");
        assertFalse(station.isBusy(), "Station should be idle after marking end");
    }

    @Test
    void processedAndWaitingQueuesBehaveFifo() {
        Station station = new Station("Test");
        Item item = new Item(3, 0);
        Robot robot = new Robot(7);

        station.addProcessed(item);
        station.addWaitingRobot(robot);

        assertSame(item, station.pollProcessed());
        assertSame(robot, station.pollWaitingRobot());
        assertNull(station.pollProcessed(), "Processed queue should now be empty");
        assertNull(station.pollWaitingRobot(), "Waiting robots queue should now be empty");
    }
}
