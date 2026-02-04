package dbg.command.step;

import com.sun.jdi.event.LocatableEvent;
import dbg.ScriptableDebugger;
import dbg.command.Command;
import dbg.model.DebugModel;

public class StepCommand implements Command {
    private final ScriptableDebugger debugger;

    public StepCommand(ScriptableDebugger debugger) {
        this.debugger = debugger;
    }

    @Override
    public void execute(DebugModel model, String[] args) {
        LocatableEvent event = (LocatableEvent) debugger.getEvent();
        debugger.requestStep(event.thread());
    }

    @Override
    public boolean keepWaiting() {
        return false;
    }
}
