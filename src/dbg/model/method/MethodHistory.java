package dbg.model.method;

import java.util.*;

public class MethodHistory {
    private final Map<String, List<MethodRecord>> historyMethod = new HashMap<>();

    public void updateMethod(String nameMethod, int step) {

        historyMethod.computeIfAbsent(nameMethod, k -> new ArrayList<>()).add(new MethodRecord(nameMethod,step));
    }

    public void addMethodRecod(MethodRecord methodRecord){
        historyMethod.computeIfAbsent(methodRecord.getNameMethod(), k -> new ArrayList<>()).add(methodRecord);
    }

    public Map<String, List<MethodRecord>> getAllhistoryMethod() {
        return historyMethod;
    }

    public List<MethodRecord> getRecordsFor(String varName) {
        return historyMethod.getOrDefault(varName, Collections.emptyList());
    }
}
