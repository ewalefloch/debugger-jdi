package dbg.command.method;

import dbg.ScriptableDebugger;
import dbg.command.Command;
import dbg.model.DebugModel;
import dbg.model.method.MethodRecord;

public class MethodCallsListCommand implements Command {
    private final ScriptableDebugger debugger;

    public MethodCallsListCommand(ScriptableDebugger debugger) {
        this.debugger = debugger;
    }

    @Override
    public void execute(DebugModel model, String[] args) {
        System.out.println("--- method RENCONTRÉES ---");
        var methodHistory = debugger.getMethodHistory();
        model.getContextData().setCurrentHistoryMethodCall(methodHistory);

        var methodHistoryRecord = methodHistory.getAllhistoryMethod();

        var keys = methodHistoryRecord.keySet();

        for (String key : keys){
            System.out.println("------");
            System.out.println("Méthod : "+ key);
            for (MethodRecord methodRecord : methodHistoryRecord.get(key)){
                System.out.println(methodRecord.getNameMethod() + " - " + methodRecord.getStep());
            }
            System.out.println("------");
        }

        System.out.println("-----------------------------");
    }

    @Override
    public boolean keepWaiting() {
        return true;
    }
}