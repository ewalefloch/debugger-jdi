package dbg.command.frame;

import com.sun.jdi.IncompatibleThreadStateException;
import com.sun.jdi.StackFrame;
import com.sun.jdi.event.LocatableEvent;
import dbg.ScriptableDebugger;
import dbg.command.Command;
import dbg.log.Logger;
import dbg.model.DebugModel;

public class FrameCommand implements Command {
    private final ScriptableDebugger debugger;

    public FrameCommand(ScriptableDebugger debugger) {
        this.debugger = debugger;
    }

    @Override
    public void execute(DebugModel model, String[] args) {
        if (args.length < 2) return;
        LocatableEvent event = (LocatableEvent) debugger.getEvent();
        try {
            int index = Integer.parseInt(args[1]);
            StackFrame frame = event.thread().frame(index);
            Logger.log("Current frame: "
                    + frame.location().declaringType().name() + "."
                    + frame.location().method().name() + ":"
                    + frame.location().lineNumber());
            model.getContextData().setCurrentFrame(frame);
        } catch (IncompatibleThreadStateException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean keepWaiting() {
        return true;
    }
}
