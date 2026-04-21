package com.junit.toggleaware.example;

import com.junit.toggleaware.exec.EnvironmentController;
import com.junit.toggleaware.exec.EnvironmentControllerProvider;

public final class TestEnvironmentControllerProvider implements EnvironmentControllerProvider {

    @Override
    public EnvironmentController getEnvironmentController() {
        return DirectExecutionEnvironmentController.INSTANCE;
    }
}
