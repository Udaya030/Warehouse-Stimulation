package org.example.view;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles visual flow elements such as inbound lane, arrows, and simple item arrival animation.
 */
public class FlowLayer {

    private final List<ArrivalMarker> incoming = new ArrayList<>();
    private double conveyorPhase = 0;
    private double receivingPulse = 0;

    public void tick(double deltaSeconds) {
        conveyorPhase = (conveyorPhase + deltaSeconds * 120) % 24;
        receivingPulse = Math.max(0, receivingPulse - deltaSeconds * 2.5);

        double speed = 0.9; // fraction per second
        incoming.removeIf(marker -> {
            marker.progress += deltaSeconds * speed;
            return marker.progress >= 1.0;
        });
    }

    public void showIncomingItem() {
        incoming.add(new ArrivalMarker());
        receivingPulse = 1.0;
    }

    public void drawInboundLane(GraphicsContext gc) {
        double laneStartX = 10;
        double laneY = 110;
        double laneHeight = 22;
        double receivingX = 50;

        gc.setFill(Color.rgb(30, 38, 48));
        gc.fillRoundRect(laneStartX - 8, laneY - 26, 32, 80, 8, 8);
        gc.setFill(Color.rgb(180, 210, 255));
        gc.fillText("Inbound", laneStartX - 4, laneY - 30);

        double beltWidth = receivingX - laneStartX + 12;
        gc.setFill(Color.rgb(70, 80, 95));
        gc.fillRoundRect(laneStartX, laneY, beltWidth, laneHeight, 8, 8);
        gc.setFill(Color.rgb(110, 190, 255, 0.35));
        for (double x = laneStartX - conveyorPhase; x < laneStartX + beltWidth; x += 18) {
            gc.fillRect(x, laneY + 4, 10, laneHeight - 8);
        }

        for (ArrivalMarker marker : incoming) {
            double x = laneStartX + 6 + marker.progress * (beltWidth - 18);
            double y = laneY + (laneHeight / 2) - 5;
            gc.setFill(marker.color);
            gc.fillRoundRect(x, y, 14, 10, 3, 3);
            gc.setStroke(Color.rgb(20, 30, 40, 0.5));
            gc.strokeRoundRect(x, y, 14, 10, 3, 3);
        }
    }

    public void drawFlowArrows(GraphicsContext gc) {
        gc.setStroke(Color.GRAY);
        gc.setLineWidth(3);
        drawRoad(gc, 250, 330, 120);
        drawRoadDiagonal(gc, 460, 190, 160, 330);
        drawRoad(gc, 250, 330, 380);
    }

    public double getConveyorPhase() {
        return conveyorPhase;
    }

    public double getReceivingPulse() {
        return receivingPulse;
    }

    private void drawRoad(GraphicsContext gc, double startX, double endX, double y) {
        double roadWidth = 28;
        double x = Math.min(startX, endX);
        double w = Math.abs(endX - startX);

        gc.setFill(Color.rgb(55, 62, 74));
        gc.fillRoundRect(x, y - roadWidth / 2, w, roadWidth, 10, 10);

        gc.setStroke(Color.rgb(255, 255, 255, 0.25));
        gc.setLineWidth(2);
        gc.strokeRoundRect(x + 2, y - roadWidth / 2 + 2, w - 4, roadWidth - 4, 8, 8);

        gc.setStroke(Color.rgb(250, 204, 92));
        gc.setLineWidth(3);
        double dash = 10;
        double gap = 8;
        double pos = x + 8 - (conveyorPhase % (dash + gap));
        while (pos < x + w - 14) {
            gc.strokeLine(pos, y, Math.min(pos + dash, x + w - 10), y);
            pos += dash + gap;
        }

        double arrowX = Math.max(startX, endX);
        double arrowY = y;
        gc.setFill(Color.rgb(255, 255, 255, 0.8));
        gc.fillPolygon(
                new double[]{arrowX - 8, arrowX, arrowX - 8},
                new double[]{arrowY - 8, arrowY, arrowY + 8},
                3
        );
    }

    private void drawRoadDiagonal(GraphicsContext gc, double startX, double startY, double endX, double endY) {
        double roadWidth = 28;

        gc.setStroke(Color.rgb(55, 62, 74));
        gc.setLineWidth(roadWidth);
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.strokeLine(startX, startY, endX, endY);

        gc.setStroke(Color.rgb(250, 204, 92));
        gc.setLineWidth(3);
        gc.setLineCap(StrokeLineCap.BUTT);
        gc.setLineDashes(12, 10);
        gc.strokeLine(startX, startY, endX, endY);
        gc.setLineDashes(null);

        double dx = endX - startX;
        double dy = endY - startY;
        double angle = Math.atan2(dy, dx);
        double len = Math.sqrt(dx * dx + dy * dy);
        if (len > 0.0001) {
            double arrowLen = 14;
            double arrowWidth = 9;
            double ax = endX;
            double ay = endY;
            double ox = Math.cos(angle);
            double oy = Math.sin(angle);
            double px = -oy;
            double py = ox;

            double x1 = ax - ox * arrowLen + px * arrowWidth;
            double y1 = ay - oy * arrowLen + py * arrowWidth;
            double x2 = ax;
            double y2 = ay;
            double x3 = ax - ox * arrowLen - px * arrowWidth;
            double y3 = ay - oy * arrowLen - py * arrowWidth;

            gc.setFill(Color.rgb(255, 255, 255, 0.8));
            gc.fillPolygon(new double[]{x1, x2, x3}, new double[]{y1, y2, y3}, 3);
        }
    }

    private static class ArrivalMarker {
        double progress = 0;
        Color color = Color.rgb(255, 170, 90);
    }
}
