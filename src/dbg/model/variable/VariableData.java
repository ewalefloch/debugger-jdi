package dbg.model.variable;

import com.sun.jdi.Field;
import com.sun.jdi.LocalVariable;
import com.sun.jdi.Value;
import java.util.Map;

public class VariableData {
    private Map<LocalVariable, Value> temporaries;
    private Map<LocalVariable, Value> arguments;
    private Map<Field, Value> instanceVariables;

    public void clear() {
        this.temporaries = null;
        this.arguments = null;
        this.instanceVariables = null;
    }

    // --- Getters & Setters ---
    public Map<LocalVariable, Value> getTemporaries() { return temporaries; }
    public void setTemporaries(Map<LocalVariable, Value> temporaries) { this.temporaries = temporaries; }

    public Map<LocalVariable, Value> getArguments() { return arguments; }
    public void setArguments(Map<LocalVariable, Value> arguments) { this.arguments = arguments; }

    public Map<Field, Value> getInstanceVariables() { return instanceVariables; }
    public void setInstanceVariables(Map<Field, Value> instanceVariables) { this.instanceVariables = instanceVariables; }
}