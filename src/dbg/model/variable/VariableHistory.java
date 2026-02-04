package dbg.model.variable;

import java.util.*;

public class VariableHistory {
    private final Map<String, List<ValueRecord>> historyVariable = new HashMap<>();
    private final Map<String, String> lastKnownValues = new HashMap<>();

    public void updateVariable(String className, String methodName, String varName, String currentValue, int currentStep) {

        String lastValue = lastKnownValues.get(varName);

        if (lastValue == null || !lastValue.equals(currentValue)) {

            lastKnownValues.put(varName, currentValue);

            historyVariable.computeIfAbsent(varName, k -> new ArrayList<>())
                    .add(new ValueRecord(currentStep, currentValue,className,methodName,varName));
        }
    }
    public Map<String, String> getLastKnownVariables() {
        return lastKnownValues;
    }

    public List<ValueRecord> getRecordsFor(String varName) {
        return historyVariable.getOrDefault(varName, Collections.emptyList());
    }
}
