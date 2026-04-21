package com.junit.toggleaware.example;

import java.util.ArrayList;
import java.util.List;

final class OrderedExecutionRecorder {

    private static final List<String> EVENTS = new ArrayList<>();

    private OrderedExecutionRecorder() {
    }

    static void reset() {
        EVENTS.clear();
    }

    static void record(String event) {
        EVENTS.add(event);
    }

    static List<String> events() {
        return List.copyOf(EVENTS);
    }
}
