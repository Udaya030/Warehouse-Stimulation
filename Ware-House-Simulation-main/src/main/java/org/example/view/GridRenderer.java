package org.example.view;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import org.example.controller.TaskController;
import org.example.model.robot.Robot;
import org.example.model.station.StorageStation;
import org.example.model.station.Station;

import java.util.Collections;
import java.util.List;

/**
 * Orchestrates rendering by delegating to flow and station sub-renderers.
 */
public class GridRenderer {

    private final Canvas canvas;
    private final RobotRenderer robotRenderer;
    private final FlowLayer flowLayer;
    private final StationRenderer stationRenderer;
    private TaskController taskController;
    private List<Robot> robots = Collections.emptyList();
    private long lastRenderNanos = System.nanoTime();

    public GridRenderer() {
        this.canvas = new Canvas(600, 500);
        this.robotRenderer = new RobotRenderer();
        this.flowLayer = new FlowLayer();
        this.stationRenderer = new StationRenderer();
        render();
    }

    public void setDataSources(TaskController taskController, List<Robot> robots) {
        this.taskController = taskController;
        this.robots = robots;
    }

    public Canvas getCanvas() {
        return canvas;
    }

    public RobotRenderer getRobotRenderer() {
        return robotRenderer;
    }

    public void showIncomingItem() {
        flowLayer.showIncomingItem();
    }

    public void render() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        long now = System.nanoTime();
        double deltaSeconds = (now - lastRenderNanos) / 1_000_000_000.0;
        lastRenderNanos = now;

        flowLayer.tick(deltaSeconds);

        gc.setFill(Color.rgb(245, 245, 245));
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());

        flowLayer.drawInboundLane(gc);
        flowLayer.drawFlowArrows(gc);

        double conveyorPhase = flowLayer.getConveyorPhase();
        double receivingPulse = flowLayer.getReceivingPulse();

        if (taskController != null) {
            stationRenderer.drawReceivingStation(gc, 50, 50, taskController.getReceiving(), receivingPulse);
            stationRenderer.drawSortingStation(gc, 350, 50, taskController.getSorting(), conveyorPhase);

            Station storage = taskController.getStorage();
            if (storage instanceof StorageStation) {
                stationRenderer.drawStorageStyled(gc, 50, 300, (StorageStation) storage);
            } else {
                stationRenderer.drawStationFallback(gc, 50, 300, "Storage",
                        storage != null && storage.isBusy(),
                        storage != null ? storage.getQueue().size() : 0,
                        receivingPulse);
            }

            stationRenderer.drawDispatchStation(gc, 350, 300, taskController.getDispatch(), conveyorPhase);

            stationRenderer.drawQueue(gc, 60, 80, taskController.getReceiving().getQueue(), Color.DARKORANGE);
            stationRenderer.drawQueue(gc, 360, 330, taskController.getDispatch().getQueue(), null);
        } else {
            stationRenderer.drawStationFallback(gc, 50, 50, "Receiving", false, 0, receivingPulse);
            stationRenderer.drawStationFallback(gc, 350, 50, "Sorting", false, 0, receivingPulse);
            stationRenderer.drawStationFallback(gc, 50, 300, "Storage", false, 0, receivingPulse);
            stationRenderer.drawStationFallback(gc, 350, 300, "Dispatch", false, 0, receivingPulse);
        }

        robotRenderer.draw(gc, robots);
    }
}
