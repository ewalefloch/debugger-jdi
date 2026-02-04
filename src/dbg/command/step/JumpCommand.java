package dbg.command.step;

import dbg.ScriptableDebugger;
import dbg.command.Command;
import dbg.model.DebugModel;

public class JumpCommand implements Command {
    private final ScriptableDebugger scriptableDebugger;

    public JumpCommand(ScriptableDebugger scriptableDebugger) {
        this.scriptableDebugger = scriptableDebugger;
    }

    @Override
    public void execute(DebugModel model, String[] args) {
        if (args.length <2 )return;

        try {
            int target = Integer.parseInt(args[1]);

            System.out.println("Time Travel: Saut temporel vers le step " + target + " (Redémarrage requis)");

            scriptableDebugger.setTargetStep(target);
            scriptableDebugger.restart();

        } catch (NumberFormatException e) {
            System.out.println("Numéro de step invalide.");
        }
    }

    @Override
    public boolean keepWaiting() {
        return false;
    }
}
