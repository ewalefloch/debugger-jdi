package dbg.command.variable;

import dbg.ScriptableDebugger;
import dbg.command.Command;
import dbg.model.DebugModel;

public class VariableListCommand implements Command {
    private final ScriptableDebugger debugger;

    public VariableListCommand(ScriptableDebugger debugger) {
        this.debugger = debugger;
    }

    @Override
    public void execute(DebugModel model, String[] args) {
        System.out.println("--- VARIABLES RENCONTRÉES ---");
        var vars = debugger.getVariableHistory().getLastKnownVariables();

        if (vars.isEmpty()) {
            System.out.println("Aucune variable enregistrée.");
        } else {
            vars.keySet().stream().sorted().forEach(v -> System.out.println(" - " + v));
        }
        System.out.println("-----------------------------");
    }

    @Override
    public boolean keepWaiting() {
        return true;
    }
}