package org.example.view;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import org.example.model.item.Item;
import org.example.model.robot.Robot;
import org.example.model.robot.RobotState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RobotRenderer {

    private final Image robotImage;

    // Robot ID -> Position
    private final Map<Integer, double[]> robotPositions;

    public RobotRenderer() {
        robotImage = new Image("images/robot.png");
        robotPositions = new HashMap<>();

        System.out.println("Robot image loaded? " + !robotImage.isError());
    }


    public void initializeRobot(int id, double startX, double startY) {
        robotPositions.put(id, new double[]{startX, startY});
    }

    public void setRobotPosition(int id, double x, double y) {
        robotPositions.put(id, new double[]{x, y});
    }

    public double[] getRobotPosition(int id) {
        return robotPositions.get(id);
    }

    public void draw(GraphicsContext gc, List<Robot> robots) {
        for (Robot robot : robots) {
            double[] pos = robotPositions.get(robot.getId());
            if (pos == null) continue;

            double x = pos[0];
            double y = pos[1];

            // state halo
            gc.setFill(colorForState(robot.getState()));
            gc.fillOval(x - 12, y - 12, 24, 24);

            // draw robot centered on its logical position
            gc.drawImage(robotImage, x - 16, y - 16, 32, 32);

            // show carried item as a small colored square on top of the robot
            if (robot.isCarryingItem()) {
                Item item = robot.getCarryingItem();
                Color itemColor = getItemColor(item);
                gc.setFill(itemColor);
                // Draw square on top of robot
                gc.fillRect(x + 10, y - 22, 8, 8);
            }
        }
    }

    private Color colorForState(RobotState state) {
        if (state == null) return Color.LIGHTGRAY;
        switch (state) {
            case IDLE:
                return Color.LIGHTGREEN;
            case MOVING:
                return Color.GOLD;
            case WORKING:
                return Color.LIGHTBLUE;
            default:
                return Color.LIGHTGRAY;
        }
    }

    /**
     * Returns the color for an item based on its type.
     * @param item The item to get the color for
     * @return Color for the item based on its type, or GRAY if no type
     */
    private Color getItemColor(Item item) {
        if (item == null) {
            return Color.GRAY;
        }
        Item.ItemType type = item.getType();
        if (type == null) {
            return Color.GRAY; // Default color when type not yet assigned
        }
        
        switch (type) {
            case RED:
                return Color.RED;
            case BLUE:
                return Color.LIGHTBLUE;
            case GREEN:
                return Color.GREEN;
            default:
                return Color.GRAY;
        }
    }
}
