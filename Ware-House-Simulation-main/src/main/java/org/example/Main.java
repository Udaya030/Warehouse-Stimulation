package org.example;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.example.data.DatabaseManager;
import org.example.view.SimulationView;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        SimulationView view = new SimulationView();

        Scene scene = new Scene(view.getRoot(), 900, 600);

        stage.setTitle("Warehouse Robot Simulator");
        stage.setScene(scene);
        stage.show();

        // Close database connection when application exits
        stage.setOnCloseRequest(e -> {
            DatabaseManager.getInstance().close();
        });
    }

    public static void main(String[] args) {
        // Add shutdown hook to ensure database connection is closed
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            DatabaseManager.getInstance().close();
        }));

        launch(args);
    }
}
