package org.example.data;

import org.example.model.item.Item;
import org.example.model.robot.Robot;
import org.example.model.station.Station;
import org.example.model.station.StorageStation;
import org.example.model.simulation.SimulationMetrics;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class DataLogger {

    private final DatabaseManager dbManager;
    private boolean enabled = true;

    public DataLogger() {
        this.dbManager = DatabaseManager.getInstance();
    }

    /**
     * Enable or disable logging.
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled && dbManager.isConnected();
    }

    /**
     * Log item arrival at a station.
     */
    public void logItemArrival(Item item, String station, long simulationTime) {
        if (!isEnabled())
            return;

        try (PreparedStatement stmt = dbManager.prepareStatement(
                "INSERT INTO item_arrivals (item_id, arrival_time, station) VALUES (?, ?, ?)")) {
            stmt.setInt(1, item.getId());
            stmt.setLong(2, simulationTime);
            stmt.setString(3, station);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DataLogger] Error logging item arrival: " + e.getMessage());
        }
    }

    /**
     * Log item dispatch (completion).
     */
    public void logItemDispatch(Item item, long simulationTime, long timeInSystem) {
        if (!isEnabled())
            return;

        try (PreparedStatement stmt = dbManager.prepareStatement(
                "INSERT INTO item_dispatches (item_id, dispatch_time, time_in_system_ms, item_type) VALUES (?, ?, ?, ?)")) {
            stmt.setInt(1, item.getId());
            stmt.setLong(2, simulationTime);
            stmt.setLong(3, timeInSystem);
            stmt.setString(4, item.getType() != null ? item.getType().name() : null);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DataLogger] Error logging item dispatch: " + e.getMessage());
        }
    }

    /**
     * Log item creation/arrival at Receiving.
     */
    public void logItemCreated(Item item, long simulationTime) {
        if (!isEnabled())
            return;

        try (PreparedStatement stmt = dbManager.prepareStatement(
                "INSERT INTO items (item_id, arrival_time, item_type, current_station) VALUES (?, ?, ?, ?)")) {
            stmt.setInt(1, item.getId());
            stmt.setLong(2, simulationTime);
            stmt.setString(3, item.getType() != null ? item.getType().name() : null);
            stmt.setString(4, item.getCurrentStation());
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DataLogger] Error logging item creation: " + e.getMessage());
        }
    }

    /**
     * Update item dispatch time when item is dispatched.
     */
    public void updateItemDispatch(Item item, long simulationTime, long timeInSystem) {
        if (!isEnabled())
            return;

        try (PreparedStatement stmt = dbManager.prepareStatement(
                "UPDATE items SET dispatch_time = ?, time_in_system_ms = ? WHERE item_id = ?")) {
            stmt.setLong(1, simulationTime);
            stmt.setLong(2, timeInSystem);
            stmt.setInt(3, item.getId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DataLogger] Error updating item dispatch: " + e.getMessage());
        }
    }

    /**
     * Log station metrics (queue sizes, utilization).
     */
    public void logStationMetrics(Station station, long simulationTime, double utilizationPct) {
        if (!isEnabled())
            return;

        try (PreparedStatement stmt = dbManager.prepareStatement(
                "INSERT INTO station_metrics (timestamp_ms, station_name, queue_size, processed_queue_size, is_busy, utilization_pct) VALUES (?, ?, ?, ?, ?, ?)")) {
            stmt.setLong(1, simulationTime);
            stmt.setString(2, station.getName());
            stmt.setInt(3, station.getQueue().size());
            stmt.setInt(4, station.getProcessedQueue().size());
            stmt.setBoolean(5, station.isBusy());
            stmt.setDouble(6, utilizationPct);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DataLogger] Error logging station metrics: " + e.getMessage());
        }
    }

    /**
     * Log storage queue metrics (red, blue, green queues).
     */
    public void logStorageQueueMetrics(StorageStation storage, long simulationTime) {
        if (!isEnabled())
            return;

        // Log red queue
        try (PreparedStatement stmt = dbManager.prepareStatement(
                "INSERT INTO storage_queue_metrics (timestamp_ms, queue_type, queue_size) VALUES (?, ?, ?)")) {
            stmt.setLong(1, simulationTime);
            stmt.setString(2, "RED");
            stmt.setInt(3, storage.getStorageRed().size());
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DataLogger] Error logging red queue: " + e.getMessage());
        }

        // Log blue queue
        try (PreparedStatement stmt = dbManager.prepareStatement(
                "INSERT INTO storage_queue_metrics (timestamp_ms, queue_type, queue_size) VALUES (?, ?, ?)")) {
            stmt.setLong(1, simulationTime);
            stmt.setString(2, "BLUE");
            stmt.setInt(3, storage.getStorageBlue().size());
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DataLogger] Error logging blue queue: " + e.getMessage());
        }

        // Log green queue
        try (PreparedStatement stmt = dbManager.prepareStatement(
                "INSERT INTO storage_queue_metrics (timestamp_ms, queue_type, queue_size) VALUES (?, ?, ?)")) {
            stmt.setLong(1, simulationTime);
            stmt.setString(2, "GREEN");
            stmt.setInt(3, storage.getStorageGreen().size());
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DataLogger] Error logging green queue: " + e.getMessage());
        }
    }

    /**
     * Log robot metrics.
     */
    public void logRobotMetrics(Robot robot, long simulationTime) {
        if (!isEnabled())
            return;

        try (PreparedStatement stmt = dbManager.prepareStatement(
                "INSERT INTO robot_metrics (timestamp_ms, robot_id, robot_state, carrying_item_id, current_station) VALUES (?, ?, ?, ?, ?)")) {
            stmt.setLong(1, simulationTime);
            stmt.setInt(2, robot.getId());
            stmt.setString(3, robot.getState() != null ? robot.getState().name() : "UNKNOWN");
            stmt.setObject(4, robot.getCarryingItem() != null ? robot.getCarryingItem().getId() : null);
            stmt.setString(5, robot.getNextStation());
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DataLogger] Error logging robot metrics: " + e.getMessage());
        }
    }

    /**
     * Log simulation summary metrics (periodic snapshot).
     */
    public void logSimulationSummary(long simulationTime, int itemsArrived, int itemsProcessed,
            double throughputPerMinute, double avgTimeInSystemMs,
            double robotUtilizationPct, int receivingQueue, int sortingQueue,
            int storageQueue, int dispatchQueue) {
        if (!isEnabled())
            return;

        try (PreparedStatement stmt = dbManager.prepareStatement(
                "INSERT INTO simulation_summary (simulation_time_ms, items_arrived, items_processed, " +
                        "throughput_per_minute, avg_time_in_system_ms, robot_utilization_pct, " +
                        "receiving_queue_size, sorting_queue_size, storage_queue_size, dispatch_queue_size) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            stmt.setLong(1, simulationTime);
            stmt.setInt(2, itemsArrived);
            stmt.setInt(3, itemsProcessed);
            stmt.setDouble(4, throughputPerMinute);
            stmt.setDouble(5, avgTimeInSystemMs);
            stmt.setDouble(6, robotUtilizationPct);
            stmt.setInt(7, receivingQueue);
            stmt.setInt(8, sortingQueue);
            stmt.setInt(9, storageQueue);
            stmt.setInt(10, dispatchQueue);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DataLogger] Error logging simulation summary: " + e.getMessage());
        }
    }

    /**
     * Log a completed simulation run duration (in simulation time).
     */
    public void logSimulationRun(long runtimeMs) {
        if (!isEnabled())
            return;

        try (PreparedStatement stmt = dbManager.prepareStatement(
                "INSERT INTO simulation_runs (runtime_ms, ended_at_ms) VALUES (?, ?)")) {
            stmt.setLong(1, runtimeMs);
            stmt.setLong(2, System.currentTimeMillis());
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DataLogger] Error logging simulation run: " + e.getMessage());
        }
    }

    /**
     * Log a simulation run summary and write it to CSV for quick reports.
     */
    public void logSimulationRunSummary(SimulationMetrics metrics, long runtimeMs) {
        // DB insert
        logSimulationRun(runtimeMs);

        // CSV output
        writeSimulationRunCsv(metrics, runtimeMs);
        // Readable box/table output
        writeSimulationRunTable(metrics, runtimeMs);
    }

    private void writeSimulationRunCsv(SimulationMetrics metrics, long runtimeMs) {
        Path dir = Paths.get("database");
        Path file = dir.resolve("simulation_runs.csv");
        try {
            Files.createDirectories(dir);
            boolean exists = Files.exists(file);
            if (!exists) {
                String header = "ended_at_ms,ended_at_local,runtime_ms,runtime_hms,speed_multiplier,items_arrived,items_processed,throughput_per_minute,avg_time_in_system_ms,avg_time_in_system_s,robot_util_pct,receiving_util_pct,sorting_util_pct,storage_util_pct,dispatch_util_pct,avg_receiving_queue,avg_sorting_queue,avg_storage_queue,avg_dispatch_queue";
                Files.writeString(file, header + System.lineSeparator(), StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND);
            }
            String endedAtMs = Long.toString(System.currentTimeMillis());
            String endedAtLocal = DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(
                    LocalDateTime.ofInstant(Instant.ofEpochMilli(System.currentTimeMillis()), ZoneId.systemDefault()));
            String runtime = Long.toString(runtimeMs);
            String runtimeHms = formatDurationHms(runtimeMs);
            String row = String.join(",",
                    endedAtMs,
                    endedAtLocal,
                    runtime,
                    runtimeHms,
                    fmtSpeed(metrics.speedMultiplier),
                    Integer.toString(metrics.itemsArrived),
                    Integer.toString(metrics.itemsProcessed),
                    fmt(metrics.throughputPerMinute) + "/min",
                    fmt(metrics.avgTimeInSystemMs),
                    fmtSeconds(metrics.avgTimeInSystemMs),
                    fmtPct(metrics.robotUtilizationPct),
                    fmtPct(metrics.receivingUtilizationPct),
                    fmtPct(metrics.sortingUtilizationPct),
                    fmtPct(metrics.storageUtilizationPct),
                    fmtPct(metrics.dispatchUtilizationPct),
                    fmt(metrics.avgReceivingQueue),
                    fmt(metrics.avgSortingQueue),
                    fmt(metrics.avgStorageQueue),
                    fmt(metrics.avgDispatchQueue));
            Files.writeString(file, row + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("[DataLogger] Error writing simulation run CSV: " + e.getMessage());
        }
    }

    private String fmt(double value) {
        return String.format("%.3f", value);
    }

    private String fmtPct(double value) {
        return String.format("%.1f%%", value);
    }

    private String fmtSpeed(double value) {
        return String.format("%.2fx", value);
    }

    private String fmtSeconds(double millis) {
        return String.format("%.2fs", millis / 1000.0);
    }

    private String formatDurationHms(long millis) {
        long totalSeconds = Math.max(0, millis) / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    private void writeSimulationRunTable(SimulationMetrics metrics, long runtimeMs) {
        Path dir = Paths.get("database");
        Path file = dir.resolve("simulation_runs.txt");
        try {
            Files.createDirectories(dir);
            String endedAtLocal = DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(
                    LocalDateTime.ofInstant(Instant.ofEpochMilli(System.currentTimeMillis()), ZoneId.systemDefault()));
            String runtimeHms = formatDurationHms(runtimeMs);

            StringBuilder sb = new StringBuilder();
            sb.append(tableBorder()).append(System.lineSeparator());
            sb.append(tableRow("Ended At", endedAtLocal));
            sb.append(tableRow("Runtime (ms)", Long.toString(runtimeMs)));
            sb.append(tableRow("Runtime (HH:MM:SS)", runtimeHms));
            sb.append(tableRow("Speed", fmtSpeed(metrics.speedMultiplier)));
            sb.append(tableRow("Items Arrived", Integer.toString(metrics.itemsArrived)));
            sb.append(tableRow("Items Processed", Integer.toString(metrics.itemsProcessed)));
            sb.append(tableRow("Throughput (/min)", fmt(metrics.throughputPerMinute)));
            sb.append(tableRow("Avg Time (ms)", fmt(metrics.avgTimeInSystemMs)));
            sb.append(tableRow("Avg Time (s)", fmtSeconds(metrics.avgTimeInSystemMs)));
            sb.append(tableRow("Robot Util", fmtPct(metrics.robotUtilizationPct)));
            sb.append(tableRow("Receiving Util", fmtPct(metrics.receivingUtilizationPct)));
            sb.append(tableRow("Sorting Util", fmtPct(metrics.sortingUtilizationPct)));
            sb.append(tableRow("Storage Util", fmtPct(metrics.storageUtilizationPct)));
            sb.append(tableRow("Dispatch Util", fmtPct(metrics.dispatchUtilizationPct)));
            sb.append(tableRow("Avg Receiving Queue", fmt(metrics.avgReceivingQueue)));
            sb.append(tableRow("Avg Sorting Queue", fmt(metrics.avgSortingQueue)));
            sb.append(tableRow("Avg Storage Queue", fmt(metrics.avgStorageQueue)));
            sb.append(tableRow("Avg Dispatch Queue", fmt(metrics.avgDispatchQueue)));
            sb.append(tableBorder()).append(System.lineSeparator());

            Files.writeString(file, sb.toString(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            System.err.println("[DataLogger] Error writing simulation run table: " + e.getMessage());
        }
    }

    private String tableBorder() {
        return "+---------------------------+------------------------------+";
    }

    private String tableRow(String label, String value) {
        String left = String.format("| %-25s", label);
        String right = String.format("| %-28s|", value);
        return left + right + System.lineSeparator();
    }
}
