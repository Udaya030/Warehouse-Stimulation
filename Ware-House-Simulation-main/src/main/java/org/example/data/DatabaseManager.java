package org.example.data;

import java.sql.*;
import java.util.Properties;

public class DatabaseManager {

    private static DatabaseManager instance;
    private Connection connection;
    
    // Database configuration - can be moved to config file
    private static final String DB_URL = "jdbc:mariadb://localhost:3306/warehouse_sim";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "Dark";
    private static final String DB_NAME = "warehouse_sim";

    private DatabaseManager() {
        // Private constructor for singleton
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    /**
     * Initialize database connection and create tables if they don't exist.
     */
    public void initialize() {
        try {
            // First, connect without database to create it if needed
            String urlWithoutDb = "jdbc:mariadb://localhost:3306/";
            Connection tempConn = DriverManager.getConnection(urlWithoutDb, DB_USER, DB_PASSWORD);
            
            // Create database if it doesn't exist
            try (Statement stmt = tempConn.createStatement()) {
                stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME);
            }
            tempConn.close();

            // Connect to the database
            Properties props = new Properties();
            props.setProperty("user", DB_USER);
            props.setProperty("password", DB_PASSWORD);
            connection = DriverManager.getConnection(DB_URL, props);
            
            // Create tables
            createTables();
            
            System.out.println("[Database] Connected to MariaDB successfully");
        } catch (SQLException e) {
            System.err.println("[Database] Connection failed: " + e.getMessage());
            e.printStackTrace();
            connection = null;
        }
    }

    /**
     * Create all necessary tables for simulation data.
     */
    private void createTables() throws SQLException {
        if (connection == null || connection.isClosed()) {
            throw new SQLException("Database connection not available");
        }

        try (Statement stmt = connection.createStatement()) {
            // Items table - tracks all items that arrive
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS items (
                    item_id INT PRIMARY KEY,
                    arrival_time BIGINT NOT NULL,
                    item_type VARCHAR(10),
                    current_station VARCHAR(50),
                    dispatch_time BIGINT,
                    time_in_system_ms BIGINT,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """);

            // Item arrivals table - tracks arrival events
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS item_arrivals (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    item_id INT NOT NULL,
                    arrival_time BIGINT NOT NULL,
                    station VARCHAR(50) NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_item_id (item_id),
                    INDEX idx_arrival_time (arrival_time)
                )
            """);

            // Item dispatches table - tracks dispatch events
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS item_dispatches (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    item_id INT NOT NULL,
                    dispatch_time BIGINT NOT NULL,
                    time_in_system_ms BIGINT NOT NULL,
                    item_type VARCHAR(10),
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_item_id (item_id),
                    INDEX idx_dispatch_time (dispatch_time)
                )
            """);

            // Station metrics table - tracks queue sizes and utilization over time
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS station_metrics (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    timestamp_ms BIGINT NOT NULL,
                    station_name VARCHAR(50) NOT NULL,
                    queue_size INT NOT NULL,
                    processed_queue_size INT NOT NULL,
                    is_busy BOOLEAN NOT NULL,
                    utilization_pct DOUBLE,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_timestamp (timestamp_ms),
                    INDEX idx_station (station_name)
                )
            """);

            // Storage queue metrics - tracks individual storage queues
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS storage_queue_metrics (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    timestamp_ms BIGINT NOT NULL,
                    queue_type VARCHAR(10) NOT NULL,
                    queue_size INT NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_timestamp (timestamp_ms),
                    INDEX idx_queue_type (queue_type)
                )
            """);

            // Robot metrics table - tracks robot activity
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS robot_metrics (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    timestamp_ms BIGINT NOT NULL,
                    robot_id INT NOT NULL,
                    robot_state VARCHAR(20) NOT NULL,
                    carrying_item_id INT,
                    current_station VARCHAR(50),
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_timestamp (timestamp_ms),
                    INDEX idx_robot_id (robot_id)
                )
            """);

            // Simulation summary table - tracks overall simulation statistics
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS simulation_summary (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    simulation_time_ms BIGINT NOT NULL,
                    items_arrived INT NOT NULL,
                    items_processed INT NOT NULL,
                    throughput_per_minute DOUBLE,
                    avg_time_in_system_ms DOUBLE,
                    robot_utilization_pct DOUBLE,
                    receiving_queue_size INT,
                    sorting_queue_size INT,
                    storage_queue_size INT,
                    dispatch_queue_size INT,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_simulation_time (simulation_time_ms)
                )
            """);

            System.out.println("[Database] Tables created successfully");
        }
    }

    /**
     * Get database connection.
     */
    public Connection getConnection() {
        return connection;
    }

    /**
     * Check if database is connected.
     */
    public boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * Close database connection.
     */
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("[Database] Connection closed");
            }
        } catch (SQLException e) {
            System.err.println("[Database] Error closing connection: " + e.getMessage());
        }
    }

    /**
     * Execute a prepared statement.
     */
    public PreparedStatement prepareStatement(String sql) throws SQLException {
        if (!isConnected()) {
            throw new SQLException("Database not connected");
        }
        return connection.prepareStatement(sql);
    }
}
