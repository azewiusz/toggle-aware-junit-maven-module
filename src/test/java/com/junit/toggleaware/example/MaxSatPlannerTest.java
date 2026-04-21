package com.junit.toggleaware.example;

import com.junit.toggleaware.plan.GreedyPlanner;
import com.junit.toggleaware.plan.MaxSatPlanner;
import com.junit.toggleaware.plan.PlannedBatch;
import com.junit.toggleaware.plan.TestRequirements;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaxSatPlannerTest {

    @Test
    void groupsCompatibleTestsIntoTheSameBatch() {
        MaxSatPlanner planner = new MaxSatPlanner();

        TestRequirements a = new TestRequirements(
            "a", "a", "A", 10,
            Map.of("feature.x", true),
            Set.of("seed-a")
        );
        TestRequirements b = new TestRequirements(
            "b", "b", "B", 20,
            Map.of("feature.x", true, "feature.y", false),
            Set.of("seed-b")
        );
        TestRequirements c = new TestRequirements(
            "c", "c", "C", 30,
            Map.of("feature.x", false),
            Set.of("seed-c")
        );

        List<PlannedBatch> batches = planner.plan(List.of(a, b, c));

        assertEquals(2, batches.size());
        assertEquals(2, batches.get(0).tests().size());
        assertEquals(1, batches.get(1).tests().size());
    }

    @Test
    void separatesConflictingClassesAcrossZeroToTenToggleStates() {
        MaxSatPlanner planner = new MaxSatPlanner();

        TestRequirements zero = requirements("zero", 0, Map.of());
        TestRequirements oneOn = requirements("oneOn", 1, Map.of("feature.0", true));
        TestRequirements fiveMixed = requirements("fiveMixed", 2, Map.of(
            "feature.0", true,
            "feature.1", false,
            "feature.2", true,
            "feature.3", false,
            "feature.4", true
        ));
        TestRequirements tenMixed = requirements("tenMixed", 3, Map.of(
            "feature.0", true,
            "feature.1", false,
            "feature.2", true,
            "feature.3", false,
            "feature.4", true,
            "feature.5", false,
            "feature.6", true,
            "feature.7", false,
            "feature.8", true,
            "feature.9", false
        ));
        TestRequirements oneOffConflict = requirements("oneOffConflict", 4, Map.of("feature.0", false));
        TestRequirements tenInverseConflict = requirements("tenInverseConflict", 5, Map.of(
            "feature.0", false,
            "feature.1", true,
            "feature.2", false,
            "feature.3", true,
            "feature.4", false,
            "feature.5", true,
            "feature.6", false,
            "feature.7", true,
            "feature.8", false,
            "feature.9", true
        ));

        List<PlannedBatch> batches = planner.plan(List.of(
            zero,
            oneOn,
            fiveMixed,
            tenMixed,
            oneOffConflict,
            tenInverseConflict
        ));

        assertEquals(2, batches.size());
        assertEquals(List.of(zero, oneOn, fiveMixed, tenMixed), batches.get(0).tests());
        assertEquals(List.of(oneOffConflict, tenInverseConflict), batches.get(1).tests());
        assertEquals(10, batches.get(0).toggleState().size());
        assertTrue(batches.get(1).tests().get(0).conflictsWith(oneOn));
        assertTrue(batches.get(1).tests().get(1).conflictsWith(tenMixed));
    }

    @Test
    void findsFewerBatchesThanGreedyOnCrownConflictGraph() {
        GreedyPlanner greedyPlanner = new GreedyPlanner();
        MaxSatPlanner maxSatPlanner = new MaxSatPlanner();

        TestRequirements u1 = requirements("u1", 1, Map.of("crown.u1.v2", true, "crown.u1.v3", true));
        TestRequirements v1 = requirements("v1", 2, Map.of("crown.u2.v1", false, "crown.u3.v1", false));
        TestRequirements u2 = requirements("u2", 3, Map.of("crown.u2.v1", true, "crown.u2.v3", true));
        TestRequirements v2 = requirements("v2", 4, Map.of("crown.u1.v2", false, "crown.u3.v2", false));
        TestRequirements u3 = requirements("u3", 5, Map.of("crown.u3.v1", true, "crown.u3.v2", true));
        TestRequirements v3 = requirements("v3", 6, Map.of("crown.u1.v3", false, "crown.u2.v3", false));

        List<TestRequirements> tests = List.of(u1, v1, u2, v2, u3, v3);

        List<PlannedBatch> greedyPlan = greedyPlanner.plan(tests);
        List<PlannedBatch> maxSatPlan = maxSatPlanner.plan(tests);

        assertEquals(3, greedyPlan.size());
        assertEquals(2, maxSatPlan.size());
        assertEquals(List.of(u1, u2, u3), maxSatPlan.get(0).tests());
        assertEquals(List.of(v1, v2, v3), maxSatPlan.get(1).tests());
    }

    private static TestRequirements requirements(String name, int order, Map<String, Boolean> toggles) {
        return new TestRequirements(name, name, name, order, toggles, Set.of());
    }
}
