package com.junit.toggleaware.plan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class GreedyPlanner implements BatchPlanner {

    @Override
    public List<PlannedBatch> plan(List<TestRequirements> tests) {
        Objects.requireNonNull(tests, "tests must not be null");

        List<TestRequirements> sorted = new ArrayList<>(tests);
        sorted.sort(Comparator
            .comparingInt(TestRequirements::suiteOrder)
            .thenComparing(TestRequirements::className)
            .thenComparing(TestRequirements::displayName));

        List<MutableBatch> batches = new ArrayList<>();
        for (TestRequirements test : sorted) {
            MutableBatch target = null;
            for (MutableBatch batch : batches) {
                if (batch.canAccept(test)) {
                    target = batch;
                    break;
                }
            }
            if (target == null) {
                target = new MutableBatch();
                batches.add(target);
            }
            target.add(test);
        }

        List<PlannedBatch> result = new ArrayList<>(batches.size());
        for (int i = 0; i < batches.size(); i++) {
            result.add(batches.get(i).freeze(i + 1));
        }
        return result;
    }

    private static final class MutableBatch {
        private final Map<String, Boolean> toggleState = new LinkedHashMap<>();
        private final Set<String> setupSteps = new LinkedHashSet<>();
        private final List<TestRequirements> tests = new ArrayList<>();

        boolean canAccept(TestRequirements test) {
            for (Map.Entry<String, Boolean> entry : test.requiredToggles().entrySet()) {
                Boolean existing = toggleState.get(entry.getKey());
                if (existing != null && !existing.equals(entry.getValue())) {
                    return false;
                }
            }
            return true;
        }

        void add(TestRequirements test) {
            toggleState.putAll(test.requiredToggles());
            setupSteps.addAll(test.setupSteps());
            tests.add(test);
        }

        PlannedBatch freeze(int batchOrder) {
            return new PlannedBatch(batchOrder, toggleState, setupSteps, tests);
        }
    }
}
