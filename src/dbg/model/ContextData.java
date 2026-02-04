package dbg.model;

import com.sun.jdi.ObjectReference;
import com.sun.jdi.StackFrame;
import dbg.model.method.MethodHistory;
import dbg.model.method.MethodRecord;
import dbg.model.variable.ValueRecord;

import java.util.List;

public class ContextData {
    private StackFrame currentFrame;
    private ObjectReference currentReceiver;
    private ObjectReference sender;
    private String currentMethodName;
    private List<StackFrame> callStack;
    private List<ValueRecord> currentHistoryVariable;
    private MethodHistory currentHistoryMethodCall;

    public void clear() {
        this.currentFrame = null;
        this.currentReceiver = null;
        this.sender = null;
        this.currentMethodName = null;
        this.callStack = null;
    }

    // --- Getters & Setters ---
    public StackFrame getCurrentFrame() {
        return currentFrame;
    }

    public void setCurrentFrame(StackFrame currentFrame) {
        this.currentFrame = currentFrame;
    }

    public ObjectReference getCurrentReceiver() {
        return currentReceiver;
    }

    public void setCurrentReceiver(ObjectReference currentReceiver) {
        this.currentReceiver = currentReceiver;
    }

    public ObjectReference getSender() {
        return sender;
    }

    public void setSender(ObjectReference sender) {
        this.sender = sender;
    }

    public String getCurrentMethodName() {
        return currentMethodName;
    }

    public void setCurrentMethodName(String currentMethodName) {
        this.currentMethodName = currentMethodName;
    }

    public List<StackFrame> getCallStack() {
        return callStack;
    }

    public void setCallStack(List<StackFrame> callStack) {
        this.callStack = callStack;
    }

    public List<ValueRecord> getCurrentHistoryVariable() {
        return currentHistoryVariable;
    }

    public void setCurrentHistoryVariable(List<ValueRecord> currentHistoryVariable) {
        this.currentHistoryVariable = currentHistoryVariable;
    }

    public MethodHistory getCurrentHistoryMethodCall() {
        return currentHistoryMethodCall;
    }

    public void setCurrentHistoryMethodCall(MethodHistory currentHistoryMethodCall) {
        this.currentHistoryMethodCall = currentHistoryMethodCall;
    }
}