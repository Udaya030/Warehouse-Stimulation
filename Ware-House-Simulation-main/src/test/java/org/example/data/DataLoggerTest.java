package org.example.data;

import org.example.model.simulation.SimulationMetrics;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataLoggerTest {

    private SimulationMetrics sampleMetrics() {
        SimulationMetrics m = new SimulationMetrics();
        m.speedMultiplier = 0.75;
        m.itemsArrived = 42;
        m.itemsProcessed = 21;
        m.throughputPerMinute = 12.345;
        m.avgTimeInSystemMs = 2500.5;
        m.robotUtilizationPct = 66.6;
        m.receivingUtilizationPct = 10.1;
        m.sortingUtilizationPct = 20.2;
        m.storageUtilizationPct = 30.3;
        m.dispatchUtilizationPct = 40.4;
        m.avgReceivingQueue = 1.1;
        m.avgSortingQueue = 2.2;
        m.avgStorageQueue = 3.3;
        m.avgDispatchQueue = 4.4;
        return m;
    }

    @Test
    void logSimulationRunSummary_writesCsvWithHeaderAndFormattedValues() throws Exception {
        DataLogger logger = new DataLogger();
        SimulationMetrics metrics = sampleMetrics();
        long runtimeMs = 5500;

        Path csvPath = Paths.get("database", "simulation_runs.csv");
        Files.createDirectories(csvPath.getParent());
        List<String> before = Files.exists(csvPath) ? Files.readAllLines(csvPath) : List.of();

        logger.logSimulationRunSummary(metrics, runtimeMs);

        List<String> after = Files.readAllLines(csvPath);
        assertFalse(after.isEmpty(), "CSV should contain header");
        assertTrue(after.size() > before.size(), "CSV should gain a new row");

        String header = after.get(0);
        assertEquals("ended_at_ms,ended_at_local,runtime_ms,runtime_hms,speed_multiplier,items_arrived,items_processed,throughput_per_minute,avg_time_in_system_ms,avg_time_in_system_s,robot_util_pct,receiving_util_pct,sorting_util_pct,storage_util_pct,dispatch_util_pct,avg_receiving_queue,avg_sorting_queue,avg_storage_queue,avg_dispatch_queue", header);

        String row = after.get(after.size() - 1);
        assertTrue(row.contains("0.75x"), "Speed should include x suffix");
        assertTrue(row.contains("/min"), "Throughput should include /min unit");
        assertTrue(row.contains("66.6%"), "Utilization values should include percent sign");
        assertTrue(row.contains("2500.500"), "Average time should be formatted to three decimals");
        assertTrue(row.contains("00:00:05"), "Runtime should be formatted as HH:MM:SS");
    }

    @Test
    void logSimulationRunSummary_writesReadableTable() throws Exception {
        DataLogger logger = new DataLogger();
        SimulationMetrics metrics = sampleMetrics();
        long runtimeMs = 1234;

        Path tablePath = Paths.get("database", "simulation_runs.txt");
        Files.createDirectories(tablePath.getParent());

        logger.logSimulationRunSummary(metrics, runtimeMs);

        assertTrue(Files.exists(tablePath), "Readable table should be created");
        String table = Files.readString(tablePath);
        assertTrue(table.contains("+---------------------------+------------------------------+"), "Table should include a border line");
        assertTrue(table.contains("Runtime (HH:MM:SS)"), "Table should include human readable runtime");
        assertTrue(table.contains("Avg Time (s)"), "Table should include seconds display");
        assertTrue(table.contains("Robot Util"), "Table should include robot utilization row");
    }
}
