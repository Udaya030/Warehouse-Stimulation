package org.example.view;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import org.example.model.item.Item;
import org.example.model.station.StorageStation;
import org.example.model.station.Station;

import java.util.Queue;

/**
 * Responsible for rendering stations and item stacks.
 */
public class StationRenderer {

    public void drawReceivingStation(GraphicsContext gc, double x, double y, Station receiving, double receivingPulse) {
        double width = 230;
        double height = 140;
        boolean busy = receiving != null && receiving.isBusy();
        int queueSize = receiving != null ? receiving.getQueue().size() : 0;
        int readySize = receiving != null ? receiving.getProcessedQueue().size() : 0;
        int totalVisible = queueSize + readySize;
        int capacity = receiving != null ? receiving.getCapacity() : 100;

        gc.setFill(Color.rgb(0, 0, 0, 0.08));
        gc.fillRoundRect(x + 3, y + 4, width + 6, height + 6, 12, 12);

        gc.setFill(Color.rgb(35, 44, 56));
        gc.fillRoundRect(x, y, width, height, 12, 12);

        Color header = busy ? Color.rgb(66, 133, 244) : Color.rgb(52, 73, 94);
        gc.setFill(header);
        gc.fillRoundRect(x, y, width, 30, 12, 12);

        gc.setFill(Color.WHITE);
        gc.fillText("Receiving Dock", x + 12, y + 20);

        double gaugeX = x + 12;
        double gaugeY = y + 40;
        double gaugeW = width - 24;
        double gaugeH = 10;
        gc.setFill(Color.rgb(255, 255, 255, 0.12));
        gc.fillRoundRect(gaugeX, gaugeY, gaugeW, gaugeH, 6, 6);
        double usedRatio = Math.min(1.0, capacity == 0 ? 0 : (double) totalVisible / capacity);
        gc.setFill(Color.rgb(255, 190, 92));
        gc.fillRoundRect(gaugeX, gaugeY, gaugeW * usedRatio, gaugeH, 6, 6);
        gc.setStroke(Color.rgb(255, 255, 255, 0.15));
        gc.setLineWidth(1);
        gc.strokeRoundRect(gaugeX, gaugeY, gaugeW, gaugeH, 6, 6);
        gc.setFill(Color.rgb(230, 235, 245, 0.9));
        gc.fillText("Q: " + totalVisible + " / " + capacity, gaugeX, gaugeY + 20);
        gc.fillText("Ready: " + readySize, gaugeX + 110, gaugeY + 20);

        gc.setStroke(Color.rgb(255, 255, 255, 0.08));
        gc.setLineWidth(1);
        for (int i = 0; i < 4; i++) {
            double lx = x + 12 + i * 50;
            gc.strokeLine(lx, y + 32, lx, y + height - 10);
        }
        for (int i = 0; i < 3; i++) {
            double ly = y + 60 + i * 26;
            gc.strokeLine(x + 12, ly, x + width - 12, ly);
        }

        java.util.List<Item> visible = new java.util.ArrayList<>();
        if (receiving != null) {
            visible.addAll(receiving.getQueue());
            visible.addAll(receiving.getProcessedQueue());
        }
        int maxToShow = Math.min(visible.size(), 18);
        int size = 14;
        int padding = 6;
        for (int i = 0; i < maxToShow; i++) {
            Item item = visible.get(i);
            Color itemColor = getItemTypeColor(item, Color.DARKORANGE);
            int col = i % 6;
            int row = i / 6;
            double cx = x + 16 + col * (size + padding);
            double cy = y + 58 + row * (size + padding);
            gc.setFill(itemColor);
            gc.fillRoundRect(cx, cy, size, size, 4, 4);
            gc.setStroke(Color.rgb(0, 0, 0, 0.25));
            gc.strokeRoundRect(cx, cy, size, size, 4, 4);
        }

        gc.setStroke(busy ? Color.rgb(66, 133, 244) : Color.rgb(85, 100, 120));
        gc.setLineWidth(2);
        gc.strokeRoundRect(x, y, width, height, 12, 12);

        if (receivingPulse > 0) {
            gc.setFill(Color.rgb(255, 200, 120, 0.25 * receivingPulse));
            gc.fillRoundRect(x - 6, y - 6, width + 12, height + 12, 16, 16);
        }
    }

    public void drawSortingStation(GraphicsContext gc, double x, double y, Station sorting, double conveyorPhase) {
        double width = 230;
        double height = 140;
        boolean busy = sorting != null && sorting.isBusy();
        int queueSize = sorting != null ? sorting.getQueue().size() : 0;
        int processedSize = sorting != null ? sorting.getProcessedQueue().size() : 0;
        Item processing = sorting != null ? sorting.getProcessingItem() : null;

        gc.setFill(Color.rgb(0, 0, 0, 0.08));
        gc.fillRoundRect(x + 3, y + 4, width + 6, height + 6, 12, 12);

        gc.setFill(Color.rgb(27, 40, 54));
        gc.fillRoundRect(x, y, width, height, 12, 12);

        Color header = busy ? Color.rgb(94, 201, 98) : Color.rgb(63, 91, 121);
        gc.setFill(header);
        gc.fillRoundRect(x, y, width, 30, 12, 12);
        gc.setFill(Color.WHITE);
        gc.fillText("Sorting Lab", x + 12, y + 20);

        gc.setFill(Color.rgb(255, 255, 255, 0.85));
        gc.fillText("In Q: " + queueSize + "  | Ready: " + processedSize, x + 12, y + 48);

        gc.setFill(Color.rgb(255, 255, 255, 0.08));
        gc.fillRoundRect(x + 12, y + 64, width - 24, 24, 8, 8);
        gc.setFill(Color.rgb(200, 210, 230, 0.9));
        gc.fillText("Processing", x + 16, y + 80);
        if (processing != null) {
            gc.setFill(getItemTypeColor(processing, Color.LIGHTGRAY));
            gc.fillRoundRect(x + width - 42, y + 66, 14, 14, 4, 4);
        }

        gc.setFill(Color.rgb(66, 75, 92));
        gc.fillRoundRect(x + 12, y + 96, width - 24, 26, 10, 10);
        gc.setStroke(Color.rgb(255, 255, 255, 0.12));
        gc.setLineWidth(1);
        gc.strokeRoundRect(x + 12, y + 96, width - 24, 26, 10, 10);
        double dash = 8;
        double gap = 10;
        double pos = x + 16 - (conveyorPhase % (dash + gap));
        gc.setStroke(Color.rgb(255, 214, 102, 0.9));
        gc.setLineWidth(2);
        while (pos < x + width - 20) {
            gc.strokeLine(pos, y + 109, Math.min(pos + dash, x + width - 20), y + 109);
            pos += dash + gap;
        }

        int maxToShow = Math.min(queueSize, 10);
        int size = 12;
        for (int i = 0; i < maxToShow; i++) {
            Item item = sorting.getQueue().toArray(new Item[0])[i];
            Color color = getItemTypeColor(item, Color.LIGHTBLUE);
            double px = x + 16 + i * 16;
            double py = y + 100;
            gc.setFill(color);
            gc.fillRoundRect(px, py, size, size, 3, 3);
            gc.setStroke(Color.rgb(0, 0, 0, 0.25));
            gc.strokeRoundRect(px, py, size, size, 3, 3);
        }

        gc.setFill(Color.rgb(52, 172, 224, 0.16));
        gc.fillRoundRect(x + width - 72, y + 60, 44, 60, 8, 8);
        gc.setStroke(Color.rgb(52, 172, 224, 0.5));
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(x + width - 72, y + 60, 44, 60, 8, 8);
        gc.setFill(Color.rgb(220, 235, 255));
        gc.fillText("Out", x + width - 62, y + 78);
        int processedToShow = Math.min(processedSize, 6);
        for (int i = 0; i < processedToShow; i++) {
            Item item = sorting.getProcessedQueue().toArray(new Item[0])[i];
            Color color = getItemTypeColor(item, Color.LIGHTBLUE);
            double px = x + width - 68 + (i % 2) * 16;
            double py = y + 84 + (i / 2) * 16;
            gc.setFill(color);
            gc.fillRoundRect(px, py, 12, 12, 3, 3);
        }

        gc.setStroke(busy ? Color.rgb(94, 201, 98) : Color.rgb(90, 110, 136));
        gc.setLineWidth(2);
        gc.strokeRoundRect(x, y, width, height, 12, 12);
    }

    public void drawDispatchStation(GraphicsContext gc, double x, double y, Station dispatch, double conveyorPhase) {
        double width = 230;
        double height = 140;
        boolean busy = dispatch != null && dispatch.isBusy();
        int queueSize = dispatch != null ? dispatch.getQueue().size() : 0;
        int doneSize = dispatch != null ? dispatch.getProcessedQueue().size() : 0;

        gc.setFill(Color.rgb(0, 0, 0, 0.08));
        gc.fillRoundRect(x + 3, y + 4, width + 6, height + 6, 12, 12);

        gc.setFill(Color.rgb(30, 33, 45));
        gc.fillRoundRect(x, y, width, height, 12, 12);

        Color header = busy ? Color.rgb(250, 170, 80) : Color.rgb(70, 78, 92);
        gc.setFill(header);
        gc.fillRoundRect(x, y, width, 30, 12, 12);
        gc.setFill(Color.WHITE);
        gc.fillText("Dispatch Dock", x + 12, y + 20);
        gc.setFill(Color.rgb(235, 240, 255, 0.9));
        gc.fillText("Q: " + queueSize, x + width - 46, y + 20);

        double doorX = x + 12;
        double doorY = y + 44;
        double doorW = width - 24;
        double doorH = 50;
        gc.setFill(Color.rgb(52, 60, 74));
        gc.fillRoundRect(doorX, doorY, doorW, doorH, 10, 10);
        gc.setStroke(Color.rgb(255, 255, 255, 0.08));
        gc.setLineWidth(1);
        gc.strokeRoundRect(doorX, doorY, doorW, doorH, 10, 10);

        gc.setStroke(Color.rgb(255, 210, 120, 0.9));
        gc.setLineWidth(3);
        double rampY = doorY + doorH + 16;
        for (double sx = doorX + 6; sx < doorX + doorW - 6; sx += 14) {
            gc.strokeLine(sx, rampY - 6, sx + 8, rampY + 6);
        }

        gc.setFill(Color.rgb(70, 80, 96));
        gc.fillRoundRect(doorX + 6, doorY + 14, doorW - 12, 16, 6, 6);
        gc.setStroke(Color.rgb(255, 255, 255, 0.12));
        gc.setLineWidth(1);
        gc.strokeRoundRect(doorX + 6, doorY + 14, doorW - 12, 16, 6, 6);
        double dash = 8;
        double gap = 10;
        double pos = doorX + 8 - (conveyorPhase % (dash + gap));
        gc.setStroke(Color.rgb(255, 214, 102, 0.9));
        gc.setLineWidth(2);
        while (pos < doorX + doorW - 10) {
            gc.strokeLine(pos, doorY + 22, Math.min(pos + dash, doorX + doorW - 10), doorY + 22);
            pos += dash + gap;
        }

        int maxToShow = Math.min(queueSize, 8);
        int size = 12;
        for (int i = 0; i < maxToShow; i++) {
            Item item = dispatch.getQueue().toArray(new Item[0])[i];
            Color color = getItemTypeColor(item, Color.GRAY);
            double px = doorX + 10 + i * 16;
            double py = doorY + 16;
            gc.setFill(color);
            gc.fillRoundRect(px, py, size, size, 3, 3);
            gc.setStroke(Color.rgb(0, 0, 0, 0.25));
            gc.strokeRoundRect(px, py, size, size, 3, 3);
        }

        gc.setFill(Color.rgb(120, 200, 120, 0.25));
        gc.fillRoundRect(x + width - 74, y + 64, 52, 42, 8, 8);
        gc.setStroke(Color.rgb(120, 200, 120, 0.5));
        gc.setLineWidth(1.2);
        gc.strokeRoundRect(x + width - 74, y + 64, 52, 42, 8, 8);
        gc.setFill(Color.rgb(210, 240, 210));
        gc.fillText("Loaded", x + width - 70, y + 82);
        int loadedShow = Math.min(doneSize, 4);
        for (int i = 0; i < loadedShow; i++) {
            Item item = dispatch.getProcessedQueue().toArray(new Item[0])[i];
            Color color = getItemTypeColor(item, Color.GRAY);
            double px = x + width - 68 + (i % 2) * 16;
            double py = y + 88 + (i / 2) * 14;
            gc.setFill(color);
            gc.fillRoundRect(px, py, 10, 10, 3, 3);
        }

        gc.setStroke(busy ? Color.rgb(250, 170, 80) : Color.rgb(100, 112, 132));
        gc.setLineWidth(2);
        gc.strokeRoundRect(x, y, width, height, 12, 12);
    }

    public void drawStorageStyled(GraphicsContext gc, double x, double y, StorageStation storage) {
        double boxWidth = 230;
        double boxHeight = 140;
        double shelfHeight = boxHeight - 50;
        boolean busy = storage.isBusy();

        int redSize = storage.getStorageRed().size();
        int blueSize = storage.getStorageBlue().size();
        int greenSize = storage.getStorageGreen().size();
        int totalQueueSize = redSize + blueSize + greenSize;

        gc.setFill(Color.rgb(0, 0, 0, 0.08));
        gc.fillRoundRect(x + 3, y + 4, boxWidth + 6, boxHeight + 6, 12, 12);

        gc.setFill(Color.rgb(26, 32, 44));
        gc.fillRoundRect(x, y, boxWidth, boxHeight, 12, 12);

        Color header = busy ? Color.rgb(98, 166, 255) : Color.rgb(56, 72, 90);
        gc.setFill(header);
        gc.fillRoundRect(x, y, boxWidth, 30, 12, 12);
        gc.setFill(Color.WHITE);
        gc.fillText("Storage Bay", x + 12, y + 20);
        gc.setFill(Color.rgb(220, 235, 255, 0.9));
        gc.fillText("Total: " + totalQueueSize, x + boxWidth - 72, y + 20);

        double startX = x + 12;
        double startY = y + 40;
        double colSpacing = 8;
        double colWidth = (boxWidth - 24 - colSpacing * 2) / 3.0;
        Color[] shelfColors = new Color[]{
                Color.rgb(255, 110, 110, 0.14),
                Color.rgb(110, 170, 255, 0.14),
                Color.rgb(110, 220, 170, 0.14)
        };

        for (int i = 0; i < 3; i++) {
            double colX = startX + i * (colWidth + colSpacing);
            gc.setFill(shelfColors[i]);
            gc.fillRoundRect(colX, startY, colWidth, shelfHeight, 10, 10);
            gc.setStroke(Color.rgb(255, 255, 255, 0.08));
            gc.setLineWidth(1);
            gc.strokeRoundRect(colX, startY, colWidth, shelfHeight, 10, 10);

            for (int s = 1; s <= 2; s++) {
                double ly = startY + s * (shelfHeight / 3.0);
                gc.strokeLine(colX + 4, ly, colX + colWidth - 4, ly);
            }
        }

        gc.setFill(Color.rgb(255, 190, 190));
        gc.fillText("Red (" + redSize + ")", startX + colWidth / 2 - 22, y + 54);
        gc.setFill(Color.rgb(190, 215, 255));
        gc.fillText("Blue (" + blueSize + ")", startX + colWidth + colSpacing + colWidth / 2 - 26, y + 54);
        gc.setFill(Color.rgb(180, 240, 200));
        gc.fillText("Green (" + greenSize + ")", startX + 2 * (colWidth + colSpacing) + colWidth / 2 - 30, y + 54);

        drawStack(gc, startX, startY + 10, colWidth, shelfHeight - 14, storage.getStorageRed(), Color.RED);
        drawStack(gc, startX + (colWidth + colSpacing), startY + 10, colWidth, shelfHeight - 14, storage.getStorageBlue(), Color.LIGHTBLUE);
        drawStack(gc, startX + 2 * (colWidth + colSpacing), startY + 10, colWidth, shelfHeight - 14, storage.getStorageGreen(), Color.GREEN);

        gc.setStroke(busy ? Color.rgb(98, 166, 255) : Color.rgb(82, 102, 126));
        gc.setLineWidth(2);
        gc.strokeRoundRect(x, y, boxWidth, boxHeight, 12, 12);
    }

    public void drawStationFallback(GraphicsContext gc, double x, double y, String label, boolean busy, int queueSize, double receivingPulse) {
        Color fill = busy ? Color.rgb(230, 245, 255) : Color.WHITE;
        if (queueSize > 8) {
            fill = Color.rgb(255, 240, 230);
        }

        double pulse = label.equals("Receiving") ? receivingPulse : 0;
        if (pulse > 0) {
            gc.setFill(Color.rgb(255, 200, 120, 0.35 * pulse));
            gc.fillRect(x - 6, y - 6, 242, 152);
        }

        gc.setFill(fill);
        gc.fillRect(x, y, 230, 140);

        Color border = busy ? Color.DODGERBLUE : Color.GRAY;
        if (queueSize > 8) border = Color.ORANGE;
        gc.setStroke(border);
        gc.setLineWidth(2);
        gc.strokeRect(x, y, 230, 140);

        gc.setFill(Color.BLACK);
        gc.fillText(label, x + 10, y + 20);
        gc.fillText("Q: " + queueSize, x + 10, y + 40);
    }

    public void drawQueue(GraphicsContext gc, double startX, double startY, Queue<Item> queue, Color defaultColor) {
        if (queue == null) return;

        int count = queue.size();
        int maxToShow = Math.min(count, 24);
        int size = 10;
        int padding = 2;

        Item[] items = queue.toArray(new Item[0]);

        for (int i = 0; i < maxToShow && i < items.length; i++) {
            Item item = items[i];
            Color itemColor = getItemTypeColor(item, defaultColor);

            int col = i % 6;
            int row = i / 6;
            double x = startX + col * (size + padding);
            double y = startY + row * (size + padding);

            gc.setFill(itemColor);
            gc.fillRect(x, y, size, size);
        }
    }

    public Color getItemTypeColor(Item item, Color defaultColor) {
        if (item == null) {
            return defaultColor != null ? defaultColor : Color.GRAY;
        }

        Item.ItemType type = item.getType();
        if (type == null) {
            return defaultColor != null ? defaultColor : Color.GRAY;
        }

        switch (type) {
            case RED:
                return Color.RED;
            case BLUE:
                return Color.LIGHTBLUE;
            case GREEN:
                return Color.GREEN;
            default:
                return defaultColor != null ? defaultColor : Color.GRAY;
        }
    }

    private void drawStack(GraphicsContext gc, double startX, double startY, double width, double height, Queue<Item> queue, Color fallback) {
        if (queue == null) return;
        Item[] items = queue.toArray(new Item[0]);
        int maxToShow = Math.min(items.length, 18);

        int cols = 3;
        int rows = Math.max(1, (int) Math.ceil(maxToShow / (double) cols));
        int boxSize = 12;
        int padding = 4;

        double colWidth = width / cols;
        double xPadding = (colWidth - boxSize) / 2.0;
        double maxHeight = rows * (boxSize + padding) - padding;
        double offsetY = Math.max(0, height - maxHeight - 6);

        for (int i = 0; i < maxToShow; i++) {
            Item item = items[i];
            Color c = getItemTypeColor(item, fallback);
            int col = i % cols;
            int row = rows - 1 - (i / cols);
            double px = startX + col * colWidth + xPadding;
            double py = startY + offsetY + row * (boxSize + padding);
            gc.setFill(c);
            gc.fillRoundRect(px, py, boxSize, boxSize, 3, 3);
            gc.setStroke(Color.rgb(0, 0, 0, 0.25));
            gc.strokeRoundRect(px, py, boxSize, boxSize, 3, 3);
        }

        if (items.length == 0) {
            gc.setStroke(Color.rgb(255, 255, 255, 0.2));
            gc.setLineWidth(1.2);
            gc.strokeRoundRect(startX + 6, startY + height - 24, width - 12, 16, 6, 6);
            gc.setFill(Color.rgb(255, 255, 255, 0.3));
            gc.fillText("Empty", startX + width / 2 - 16, startY + height - 12);
        }
    }
}
