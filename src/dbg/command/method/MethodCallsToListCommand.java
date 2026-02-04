package dbg.command.method;

import dbg.ScriptableDebugger;
import dbg.command.Command;
import dbg.model.DebugModel;
import dbg.model.method.MethodHistory;
import dbg.model.method.MethodRecord;

import java.util.List;

public class MethodCallsToListCommand implements Command {
    private final ScriptableDebugger debugger;

    public MethodCallsToListCommand(ScriptableDebugger debugger) {
        this.debugger = debugger;
    }

    @Override
    public void execute(DebugModel model, String[] args) {
        if (args.length < 2){
            System.err.println("un argument attendue");
            return;
        }
        var methodHistory = debugger.getMethodHistory().getAllhistoryMethod();

        String key = args[1];
        List<MethodRecord> record = methodHistory.get(key);
        MethodHistory method = new MethodHistory();
        System.out.println("Method : " + key);
        for (MethodRecord methodRecord : record){
            method.addMethodRecod(methodRecord);
            System.out.println(methodRecord.getNameMethod() + " - " + methodRecord.getStep());
        }
        model.getContextData().setCurrentHistoryMethodCall(method);
        System.out.println("------");

        System.out.println("-----------------------------");
    }

    @Override
    public boolean keepWaiting() {
        return true;
    }
}