package dbg.model;

import com.sun.jdi.VirtualMachine;
import com.sun.jdi.event.LocatableEvent;
import dbg.model.breakpoint.BreakpointData;
import dbg.model.variable.VariableData;

import java.beans.PropertyChangeSupport;

public class DebugModel {
    private VirtualMachine vm;
    private LocatableEvent event;
    private final PropertyChangeSupport support;

    private final ContextData contextData;
    private final VariableData variableData;
    private final BreakpointData breakpointData;
    private String currentFileName;

    public DebugModel() {
        this.support = new PropertyChangeSupport(this);
        this.contextData = new ContextData();
        this.variableData = new VariableData();
        this.breakpointData = new BreakpointData();
    }

    public void setContext(VirtualMachine vm, LocatableEvent event) {
        this.vm = vm;
        this.event = event;
        contextData.clear();
        variableData.clear();

        support.firePropertyChange("context", null, event);
    }


    public ContextData getContextData() {
        return contextData;
    }

    public VariableData getVariableData() {
        return variableData;
    }

    public BreakpointData getBreakpointData() {
        return breakpointData;
    }

    public VirtualMachine getVm() {
        return vm;
    }

    public LocatableEvent getEvent() {
        return event;
    }

    public PropertyChangeSupport getSupport() {
        return support;
    }

    public String getCurrentFileName() {
        return currentFileName;
    }

    public void setCurrentFileName(String currentFileName) {
        this.currentFileName = currentFileName;
    }
}