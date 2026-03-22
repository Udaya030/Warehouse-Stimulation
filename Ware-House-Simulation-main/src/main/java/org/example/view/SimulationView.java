package org.example.view;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.example.controller.SimulationController;

public class SimulationView {

    private final BorderPane root;
    private final SimulationController controller;

    private final GridRenderer gridRenderer;
    private final Dashboard dashboard;


    public SimulationView() {
        root = new BorderPane();
        controller = new SimulationController();

        gridRenderer = new GridRenderer();
        dashboard = new Dashboard();

        // Connect controller to UI components
        controller.setGridRenderer(gridRenderer);
        controller.setDashboard(dashboard);

        root.setTop(createControlPanel());
        root.setCenter(gridRenderer.getCanvas());
        root.setRight(dashboard.getPanel());
    }

    public BorderPane getRoot() {
        return root;
    }

    private HBox createControlPanel() {

        Label title = new Label("Controls");
        title.setStyle("-fx-font-weight: bold; -fx-text-fill: #1f2633;");

        // Buttons
        Button startBtn = new Button("Start");
        Button pauseBtn = new Button("Pause");
        Button stopBtn = new Button("Stop");
        Button speedUpBtn = new Button("Speed x2");
        Button slowDownBtn = new Button("Speed /2");

        startBtn.setStyle("-fx-background-color: #4caf50; -fx-text-fill: white; -fx-font-weight: bold;");
        pauseBtn.setStyle("-fx-background-color: #ffb300; -fx-text-fill: #1f2633; -fx-font-weight: bold;");
        stopBtn.setStyle("-fx-background-color: #e53935; -fx-text-fill: white; -fx-font-weight: bold;");
        speedUpBtn.setStyle("-fx-background-color: #3949ab; -fx-text-fill: white; -fx-font-weight: bold;");
        slowDownBtn.setStyle("-fx-background-color: #546e7a; -fx-text-fill: white; -fx-font-weight: bold;");

        // Robot stepper
        Label robotLabel = new Label("Robots");
        robotLabel.setStyle("-fx-text-fill: #1f2633; -fx-font-weight: bold;");
        Label robotCountLabel = new Label(Integer.toString(Math.max(3, controller.getRobotCount())));
        robotCountLabel.setStyle("-fx-text-fill: #1f2633; -fx-font-size: 14px; -fx-font-weight: bold;");

        Button decRobot = new Button("-");
        Button incRobot = new Button("+");
        decRobot.setPrefWidth(32);
        incRobot.setPrefWidth(32);
        decRobot.setStyle("-fx-background-color: #eceff4; -fx-text-fill: #1f2633; -fx-font-weight: bold;");
        incRobot.setStyle("-fx-background-color: #eceff4; -fx-text-fill: #1f2633; -fx-font-weight: bold;");

        Runnable refreshRobotButtons = () -> {
            int count = controller.getRobotCount();
            robotCountLabel.setText(Integer.toString(count));
            decRobot.setDisable(count <= 3);
            incRobot.setDisable(count >= 10);
        };

        // Button actions
        startBtn.setOnAction(e -> {
            controller.startSimulation(Integer.toString(controller.getRobotCount()), null);
            refreshRobotButtons.run();
        });
        pauseBtn.setOnAction(e -> controller.pauseSimulation());
        stopBtn.setOnAction(e -> {
            controller.stopSimulation();
            refreshRobotButtons.run();
        });
        speedUpBtn.setOnAction(e -> controller.speedUpSimulation());
        slowDownBtn.setOnAction(e -> controller.slowDownSimulation());

        decRobot.setOnAction(e -> {
            controller.decrementRobots();
            refreshRobotButtons.run();
        });
        incRobot.setOnAction(e -> {
            controller.incrementRobots();
            refreshRobotButtons.run();
        });

        refreshRobotButtons.run();

        VBox robotBox = new VBox(4, robotLabel, new HBox(4, decRobot, robotCountLabel, incRobot));
        robotBox.setPadding(new Insets(0, 0, 0, 10));

        HBox panel = new HBox(12, title, startBtn, pauseBtn, stopBtn, slowDownBtn, speedUpBtn, robotBox);
        panel.setPadding(new Insets(12));
        panel.setStyle("-fx-background-color: linear-gradient(to right, #f7f9fc, #e9eff7); -fx-border-color: #cfd8e3; -fx-border-width: 0 0 1 0;");

        return panel;
    }
}
