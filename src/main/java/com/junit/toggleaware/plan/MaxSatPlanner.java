package com.junit.toggleaware.plan;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Exact minimum-batch planner for the toggle-conflict graph.
 *
 * <p>The objective is the same as a MaxSAT formulation of the batching problem:
 * maximize the number of compatible test pairs that can share a batch while
 * minimizing the number of batches. This implementation solves the equivalent
 * minimum graph-coloring problem for the conflict graph via deterministic
 * branch-and-bound.
 */
public final class MaxSatPlanner implements BatchPlanner {

    @Override
    public List<PlannedBatch> plan(List<TestRequirements> tests) {
        Objects.requireNonNull(tests, "tests must not be null");
        if (tests.isEmpty()) {
            return List.of();
        }

        List<TestRequirements> sorted = new ArrayList<>(tests);
        sorted.sort(Comparator
            .comparingInt(TestRequirements::suiteOrder)
            .thenComparing(TestRequirements::className)
            .thenComparing(TestRequirements::displayName));

        boolean[][] conflicts = buildConflictMatrix(sorted);
        int[] searchOrder = buildSearchOrder(conflicts);

        int[] greedyAssignment = greedyUpperBound(conflicts, sorted.size());
        SearchState state = new SearchState(greedyAssignment, countColors(greedyAssignment));
        search(0, searchOrder, conflicts, new int[sorted.size()], new ArrayList<>(), state);

        return freeze(sorted, state.bestAssignment());
    }

    private void search(
        int depth,
        int[] searchOrder,
        boolean[][] conflicts,
        int[] assignment,
        List<List<Integer>> colors,
        SearchState state
    ) {
        if (colors.size() >= state.bestColorCount()) {
            return;
        }
        if (depth == searchOrder.length) {
            state.updateBest(Arrays.copyOf(assignment, assignment.length), colors.size());
            return;
        }

        int vertex = searchOrder[depth];
        for (int color = 0; color < colors.size(); color++) {
            if (!canPlace(vertex, colors.get(color), conflicts)) {
                continue;
            }
            colors.get(color).add(vertex);
            assignment[vertex] = color;
            search(depth + 1, searchOrder, conflicts, assignment, colors, state);
            colors.get(color).remove(colors.get(color).size() - 1);
        }

        if (colors.size() + 1 >= state.bestColorCount()) {
            return;
        }

        List<Integer> newColor = new ArrayList<>();
        newColor.add(vertex);
        colors.add(newColor);
        assignment[vertex] = colors.size() - 1;
        search(depth + 1, searchOrder, conflicts, assignment, colors, state);
        colors.remove(colors.size() - 1);
    }

    private boolean canPlace(int vertex, List<Integer> colorMembers, boolean[][] conflicts) {
        for (int member : colorMembers) {
            if (conflicts[vertex][member]) {
                return false;
            }
        }
        return true;
    }

    private boolean[][] buildConflictMatrix(List<TestRequirements> tests) {
        boolean[][] conflicts = new boolean[tests.size()][tests.size()];
        for (int i = 0; i < tests.size(); i++) {
            for (int j = i + 1; j < tests.size(); j++) {
                boolean conflict = tests.get(i).conflictsWith(tests.get(j)) || tests.get(j).conflictsWith(tests.get(i));
                conflicts[i][j] = conflict;
                conflicts[j][i] = conflict;
            }
        }
        return conflicts;
    }

    private int[] buildSearchOrder(boolean[][] conflicts) {
        List<Integer> order = new ArrayList<>(conflicts.length);
        for (int i = 0; i < conflicts.length; i++) {
            order.add(i);
        }
        order.sort(Comparator
            .comparingInt((Integer index) -> -degree(index, conflicts))
            .thenComparingInt(Integer::intValue));
        return order.stream().mapToInt(Integer::intValue).toArray();
    }

    private int degree(int index, boolean[][] conflicts) {
        int degree = 0;
        for (boolean conflict : conflicts[index]) {
            if (conflict) {
                degree++;
            }
        }
        return degree;
    }

    private int[] greedyUpperBound(boolean[][] conflicts, int size) {
        int[] assignment = new int[size];
        Arrays.fill(assignment, -1);
        int colorCount = 0;

        for (int vertex = 0; vertex < size; vertex++) {
            int color = 0;
            while (color < colorCount && colorConflicts(vertex, color, assignment, conflicts)) {
                color++;
            }
            if (color == colorCount) {
                colorCount++;
            }
            assignment[vertex] = color;
        }
        return assignment;
    }

    private boolean colorConflicts(int vertex, int color, int[] assignment, boolean[][] conflicts) {
        for (int other = 0; other < assignment.length; other++) {
            if (assignment[other] == color && conflicts[vertex][other]) {
                return true;
            }
        }
        return false;
    }

    private int countColors(int[] assignment) {
        int maxColor = -1;
        for (int color : assignment) {
            maxColor = Math.max(maxColor, color);
        }
        return maxColor + 1;
    }

    private List<PlannedBatch> freeze(List<TestRequirements> sorted, int[] assignment) {
        List<BatchSeed> seeds = new ArrayList<>();
        Map<Integer, BatchSeed> byColor = new LinkedHashMap<>();

        for (int index = 0; index < assignment.length; index++) {
            int color = assignment[index];
            BatchSeed seed = byColor.computeIfAbsent(color, ignored -> {
                BatchSeed created = new BatchSeed();
                seeds.add(created);
                return created;
            });
            seed.add(index, sorted.get(index));
        }

        seeds.sort(Comparator.comparingInt(BatchSeed::firstIndex));

        List<PlannedBatch> batches = new ArrayList<>(seeds.size());
        for (int i = 0; i < seeds.size(); i++) {
            batches.add(seeds.get(i).freeze(i + 1));
        }
        return batches;
    }

    private static final class SearchState {
        private int[] bestAssignment;
        private int bestColorCount;

        private SearchState(int[] bestAssignment, int bestColorCount) {
            this.bestAssignment = bestAssignment;
            this.bestColorCount = bestColorCount;
        }

        int[] bestAssignment() {
            return bestAssignment;
        }

        int bestColorCount() {
            return bestColorCount;
        }

        void updateBest(int[] candidate, int colorCount) {
            bestAssignment = candidate;
            bestColorCount = colorCount;
        }
    }

    private static final class BatchSeed {
        private final Map<String, Boolean> toggleState = new LinkedHashMap<>();
        private final Set<String> setupSteps = new LinkedHashSet<>();
        private final List<TestRequirements> tests = new ArrayList<>();
        private int firstIndex = Integer.MAX_VALUE;

        void add(int index, TestRequirements test) {
            firstIndex = Math.min(firstIndex, index);
            toggleState.putAll(test.requiredToggles());
            setupSteps.addAll(test.setupSteps());
            tests.add(test);
        }

        int firstIndex() {
            return firstIndex;
        }

        PlannedBatch freeze(int batchOrder) {
            return new PlannedBatch(batchOrder, toggleState, setupSteps, tests);
        }
    }
}
