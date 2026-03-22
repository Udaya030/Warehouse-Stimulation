package org.example.controller;

import org.example.model.robot.Robot;

import java.util.List;

public class RobotController {

    private final List<Robot> robots;

    public RobotController(List<Robot> robots) {
        this.robots = robots;
    }

    public List<Robot> getRobots() {
        return robots;
    }
}
