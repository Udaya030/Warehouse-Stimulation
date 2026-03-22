# Database Setup for Warehouse Simulation

## Prerequisites

1. **MariaDB Server** must be installed and running
   - Download from: https://mariadb.org/download/
   - Default port: 3306

## Database Configuration

The database connection settings are configured in `DatabaseManager.java`:

```java
private static final String DB_URL = "jdbc:mariadb://localhost:3306/warehouse_sim";
private static final String DB_USER = "root";
private static final String DB_PASSWORD = "root"; // Change as needed
```

**Important:** Update `DB_USER` and `DB_PASSWORD` in `DatabaseManager.java` to match your MariaDB credentials.

## Automatic Setup

The application will automatically:
1. Create the database `warehouse_sim` if it doesn't exist
2. Create all required tables on first run

## Database Schema

The following tables are created automatically:

### 1. `items`
Tracks all items in the system:
- `item_id` (INT, PRIMARY KEY)
- `arrival_time` (BIGINT) - Simulation time when item arrived
- `item_type` (VARCHAR) - RED, BLUE, or GREEN
- `current_station` (VARCHAR) - Current station name
- `dispatch_time` (BIGINT) - When item was dispatched
- `time_in_system_ms` (BIGINT) - Total time item spent in system
- `created_at` (TIMESTAMP) - Database record creation time

### 2. `item_arrivals`
Logs every item arrival event:
- `id` (BIGINT, AUTO_INCREMENT, PRIMARY KEY)
- `item_id` (INT) - Reference to item
- `arrival_time` (BIGINT) - Simulation time
- `station` (VARCHAR) - Station where item arrived
- `created_at` (TIMESTAMP)

### 3. `item_dispatches`
Logs every item dispatch event:
- `id` (BIGINT, AUTO_INCREMENT, PRIMARY KEY)
- `item_id` (INT) - Reference to item
- `dispatch_time` (BIGINT) - Simulation time
- `time_in_system_ms` (BIGINT) - Total time in system
- `item_type` (VARCHAR) - Item type
- `created_at` (TIMESTAMP)

### 4. `station_metrics`
Periodic snapshots of station metrics (logged every 5 seconds):
- `id` (BIGINT, AUTO_INCREMENT, PRIMARY KEY)
- `timestamp_ms` (BIGINT) - Simulation time
- `station_name` (VARCHAR) - Station name
- `queue_size` (INT) - Current queue size
- `processed_queue_size` (INT) - Items being processed
- `is_busy` (BOOLEAN) - Whether station is busy
- `utilization_pct` (DOUBLE) - Station utilization percentage
- `created_at` (TIMESTAMP)

### 5. `storage_queue_metrics`
Tracks individual storage queues (RED, BLUE, GREEN):
- `id` (BIGINT, AUTO_INCREMENT, PRIMARY KEY)
- `timestamp_ms` (BIGINT) - Simulation time
- `queue_type` (VARCHAR) - RED, BLUE, or GREEN
- `queue_size` (INT) - Current queue size
- `created_at` (TIMESTAMP)

### 6. `robot_metrics`
Tracks robot activity:
- `id` (BIGINT, AUTO_INCREMENT, PRIMARY KEY)
- `timestamp_ms` (BIGINT) - Simulation time
- `robot_id` (INT) - Robot identifier
- `robot_state` (VARCHAR) - Current robot state
- `carrying_item_id` (INT) - Item being carried (if any)
- `current_station` (VARCHAR) - Current station
- `created_at` (TIMESTAMP)

### 7. `simulation_summary`
Overall simulation statistics (logged every 5 seconds):
- `id` (BIGINT, AUTO_INCREMENT, PRIMARY KEY)
- `simulation_time_ms` (BIGINT) - Simulation time
- `items_arrived` (INT) - Total items arrived
- `items_processed` (INT) - Total items processed
- `throughput_per_minute` (DOUBLE) - Items per minute
- `avg_time_in_system_ms` (DOUBLE) - Average time in system
- `robot_utilization_pct` (DOUBLE) - Robot utilization
- `receiving_queue_size` (INT)
- `sorting_queue_size` (INT)
- `storage_queue_size` (INT)
- `dispatch_queue_size` (INT)
- `created_at` (TIMESTAMP)

## Sample Queries for Reporting

### Total Items Arrived
```sql
SELECT COUNT(*) as total_arrived FROM item_arrivals;
```

### Total Items Dispatched
```sql
SELECT COUNT(*) as total_dispatched FROM item_dispatches;
```

### Items Arrived by Type
```sql
SELECT item_type, COUNT(*) as count 
FROM items 
WHERE item_type IS NOT NULL
GROUP BY item_type;
```

### Average Time in System
```sql
SELECT AVG(time_in_system_ms) as avg_time_ms,
       AVG(time_in_system_ms) / 1000.0 as avg_time_seconds
FROM item_dispatches;
```

### Throughput Over Time
```sql
SELECT 
    DATE_FORMAT(created_at, '%Y-%m-%d %H:%i') as time_period,
    COUNT(*) as items_dispatched
FROM item_dispatches
GROUP BY time_period
ORDER BY time_period;
```

### Station Utilization Over Time
```sql
SELECT 
    station_name,
    AVG(utilization_pct) as avg_utilization,
    MAX(utilization_pct) as max_utilization
FROM station_metrics
GROUP BY station_name;
```

### Storage Queue Sizes Over Time
```sql
SELECT 
    queue_type,
    AVG(queue_size) as avg_size,
    MAX(queue_size) as max_size
FROM storage_queue_metrics
GROUP BY queue_type;
```

### Robot Activity Summary
```sql
SELECT 
    robot_id,
    COUNT(*) as activity_count,
    COUNT(DISTINCT robot_state) as states_used
FROM robot_metrics
GROUP BY robot_id
ORDER BY robot_id;
```

## Troubleshooting

### Connection Failed
- Ensure MariaDB server is running
- Check that the port (3306) is correct
- Verify username and password in `DatabaseManager.java`
- Check MariaDB user permissions

### Tables Not Created
- Check MariaDB logs for errors
- Ensure the database user has CREATE TABLE permissions
- The application will continue without database logging if connection fails

### Performance Issues
- Consider adding indexes for frequently queried columns
- The application logs metrics every 5 seconds by default
- Adjust `METRICS_LOG_INTERVAL_MS` in `SimulationEngine.java` if needed

