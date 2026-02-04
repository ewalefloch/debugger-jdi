package dbg.command.breakpoint;

import com.sun.jdi.AbsentInformationException;
import com.sun.jdi.request.BreakpointRequest;
import dbg.ScriptableDebugger;
import dbg.command.Command;
import dbg.log.Logger;
import dbg.model.DebugModel;

public class BreakOnceCommand implements Command {
    private final ScriptableDebugger debugger;

    /***
        installe un point d’arrêt à
        la ligne lineNumber du fichier fileName. Ce point d’arrêt se désinstalle après
        avoir été atteint.
    ***/
    public BreakOnceCommand(ScriptableDebugger debugger) {
        this.debugger = debugger;
    }

    @Override
    public void execute(DebugModel model, String[] args) {
        if (args.length < 3) {
            return;
        }

        String className = args[1];
        int lineNumber = Integer.parseInt(args[2]);

        BreakpointRequest bpReq = null;
        try {
            bpReq = debugger.setBreakPoint(className, lineNumber,model);
        } catch (AbsentInformationException e) {
            throw new RuntimeException(e);
        }

        if (bpReq != null) {
            bpReq.putProperty("break-once", true);
            Logger.log("Breakpoint unique ajouté à " + className + ":" + lineNumber);
        } else {
            Logger.log("Erreur lors de la création du breakpoint.");
        }
    }

    @Override
    public boolean keepWaiting() {
        return true;
    }
}