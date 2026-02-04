package dbg.command.variable;

import dbg.ScriptableDebugger;
import dbg.command.Command;
import dbg.model.DebugModel;
import dbg.model.variable.ValueRecord;

public class VariableHistoryListCommand implements Command {
    private final ScriptableDebugger debugger;

    public VariableHistoryListCommand(ScriptableDebugger debugger) {
        this.debugger = debugger;
    }

    @Override
    public void execute(DebugModel model, String[] args) {
        if (args.length < 2) {
            System.out.println("Valeur inconnues");
            return;
        }

        String varKey = args[1];
        var records = debugger.getVariableHistory().getRecordsFor(varKey);
        model.getContextData().setCurrentHistoryVariable(records);
        if (records.isEmpty()) {
            System.out.println("Aucun historique trouvé pour : " + varKey);
        } else {
            System.out.println("--- Historique de " + varKey + " ---");
            for (ValueRecord rec : records) {
                System.out.println("Classe : " + rec.get_class() + " Method " + rec.get_method() + " Step " + rec.getStep() + " : " + rec.getValue());
            }
            System.out.println("-------------------------------------");
        }
    }

    @Override
    public boolean keepWaiting() {
        return true;
    }
}