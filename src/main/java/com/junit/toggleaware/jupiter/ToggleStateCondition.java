package com.junit.toggleaware.jupiter;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.Map;

public final class ToggleStateCondition implements ExecutionCondition {

    private static final ConditionEvaluationResult ENABLED =
        ConditionEvaluationResult.enabled("Toggle state requirements satisfied");

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        Map<String, Boolean> required = ToggleStateContextExtension.resolveRequiredToggles(context);

        if (!TestRunContext.isLauncherManaged()) {
            return ConditionEvaluationResult.enabled(
                "No launcher-managed ToggleAware batch detected; allowing direct IDE/JUnit execution"
            );
        }

        Map<String, Boolean> actual = TestRunContext.currentToggleState();
        for (Map.Entry<String, Boolean> entry : required.entrySet()) {
            Boolean currentValue = actual.get(entry.getKey());
            if (currentValue == null || !currentValue.equals(entry.getValue())) {
                return ConditionEvaluationResult.disabled(
                    "Required toggle state not satisfied: " + entry.getKey() + "=" + entry.getValue()
                );
            }
        }
        return ENABLED;
    }

}
