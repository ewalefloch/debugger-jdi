package dbg.model;

import java.util.*;

public class VariableHistory {
    private final Map<String, List<ValueRecord>> historyVariable = new HashMap<>();
    private final Map<String, String> lastKnownValues = new HashMap<>();

    public void updateVariable(String className, String methodName, String varName, String currentValue, int currentStep) {
        String key = varName;

        String lastValue = lastKnownValues.get(key);

        if (lastValue == null || !lastValue.equals(currentValue)) {

            lastKnownValues.put(key, currentValue);

            historyVariable.computeIfAbsent(key, k -> new ArrayList<>())
                    .add(new ValueRecord(currentStep, currentValue,className,methodName));
        }
    }
    public Map<String, String> getLastKnownVariables() {
        return lastKnownValues;
    }

    public List<ValueRecord> getRecordsFor(String varName) {
        return historyVariable.getOrDefault(varName, Collections.emptyList());
    }
}
