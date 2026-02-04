package dbg;

import com.sun.jdi.*;
import com.sun.jdi.connect.Connector;
import com.sun.jdi.connect.IllegalConnectorArgumentsException;
import com.sun.jdi.connect.LaunchingConnector;
import com.sun.jdi.connect.VMStartException;
import com.sun.jdi.event.*;
import com.sun.jdi.request.*;
import com.sun.jdi.Location;
import dbg.log.Logger;
import dbg.model.*;
import dbg.model.method.MethodHistory;
import dbg.model.method.MethodRecord;
import dbg.model.variable.ValueRecord;
import dbg.model.variable.VariableData;
import dbg.model.variable.VariableHistory;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class ScriptableDebugger {

    private Class debugClass;
    private VirtualMachine vm;
    private Event currentEvent;
    private Intepreter intepreter;
    private final DebugModel model = new DebugModel();

    //TTQ
    private int stepCount = 0;
    private int stepCountTotal = 0;
    private int targetStep = -1;
    private boolean isReplaying = false;
    private boolean isRecording = true;
    private final VariableHistory variableHistory = new VariableHistory();
    private final MethodHistory methodHistory = new MethodHistory();

    public VirtualMachine connectAndLaunchVM() throws IOException, IllegalConnectorArgumentsException, VMStartException {
        LaunchingConnector launchingConnector = Bootstrap.virtualMachineManager().defaultConnector();
        Map<String, Connector.Argument> arguments = launchingConnector.defaultArguments();

        arguments.get("main").setValue(debugClass.getName());

        String currentClasspath = System.getProperty("java.class.path");
        Connector.Argument options = arguments.get("options");
        if (options != null) {
            options.setValue("-cp \"" + currentClasspath + "\"");
        }

        System.out.println("Debugger lancé avec classpath : " + currentClasspath);
        return launchingConnector.launch(arguments);
    }

    public void attachTo(Class debuggeeClass) {
        this.debugClass = debuggeeClass;
        try {
            vm = connectAndLaunchVM();
            enableClassPrepareRequest(vm);
            enableMethodEntryRequest(vm);
            startDebugger();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void enableClassPrepareRequest(VirtualMachine vm) {
        ClassPrepareRequest classPrepareRequest = vm.eventRequestManager().createClassPrepareRequest();
        classPrepareRequest.addClassFilter(debugClass.getName());
        classPrepareRequest.enable();
    }

    public void enableMethodEntryRequest(VirtualMachine vm){
        MethodEntryRequest methodEntryRequest = vm.eventRequestManager().createMethodEntryRequest();

        methodEntryRequest.addClassFilter("dbg.test.*");
        methodEntryRequest.setSuspendPolicy(EventRequest.SUSPEND_EVENT_THREAD);
        methodEntryRequest.enable();
    }

    public void restart() {
        System.out.println("--- RESTARTING VM ---");
        try {
            if (vm != null) {
                try {
                    vm.exit(0);
                } catch (VMDisconnectedException e) {
                    //ignore
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            stepCount = 0;
            isRecording = false;
            vm = connectAndLaunchVM();
            enableClassPrepareRequest(vm);
            startDebugger();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void startDebugger() throws VMDisconnectedException, InterruptedException, AbsentInformationException {
        EventSet eventSet = null;
        intepreter = new Intepreter(this);

        while ((eventSet = vm.eventQueue().remove()) != null) {
            for (Event event : eventSet) {
                try {
                    if (event instanceof VMDisconnectEvent) {
                        if (isRecording) {
                            stepCountTotal = stepCount;
                            targetStep = 1;
                            restart();
                            return;
                        }
                        System.out.println("=== Fin du programme cible ===");
                        InputStreamReader reader = new InputStreamReader(vm.process().getInputStream());
                        OutputStreamWriter writer = new OutputStreamWriter(System.out);
                        try {
                            reader.transferTo(writer);
                            writer.flush();
                        } catch (IOException e) {
                            Logger.log("Target VM input stream reading error.");
                        }
                        Logger.saveLogFile();
                        return;

                    }

                    if (event instanceof ClassPrepareEvent) {
                        ClassPrepareEvent classPrep = (ClassPrepareEvent) event;
                        ReferenceType refType = classPrep.referenceType();
                        List<Method> mains = refType.methodsByName("main");
                        if (!mains.isEmpty()) {
                            Method mainMethod = mains.get(0);
                            if (mainMethod != null) {
                                BreakpointRequest bpReq = vm.eventRequestManager().createBreakpointRequest(mainMethod.location());
                                bpReq.putProperty("init-main", true);
                                bpReq.enable();
                            }
                        }
                    }

                    if (event instanceof MethodEntryEvent meEvent && isRecording){
                        recordMethod(meEvent.thread());
                    }

                    if (event instanceof StepEvent) {
                        vm.eventRequestManager().deleteEventRequest(event.request());
                        stepCount++;
                        if (isRecording) {
                            requestStep(((StepEvent) event).thread());
                            recordVariables(((StepEvent) event).thread());
                        }
                    }

                    if (event instanceof BreakpointEvent bpEvent) {
                        BreakpointRequest req = (BreakpointRequest) bpEvent.request();
                        if (req.getProperty("init-main") != null) {
                            req.disable();
                            requestStep(bpEvent.thread());
                        }

                        if (req.getProperty("break-once") != null) {
                            vm.eventRequestManager().deleteEventRequest(req);
                        }

                        if (isRecording && req.getProperty("init-main") == null) {
                            requestStep(bpEvent.thread());
                        }
                    }

                    if (event instanceof LocatableEvent && !isRecording) {
                        currentEvent = event;
                        model.setContext(vm, (LocatableEvent) currentEvent);
                        refreshModelState(model);
                        if ((targetStep != -1 && stepCount < targetStep)) {
                            isReplaying = true;
                            requestStep(((LocatableEvent) event).thread());
                        } else {
                            if (isReplaying) {
                                System.out.println("Parcours terminé ! Arrivé au step " + stepCount);
                                isReplaying = false;
                                targetStep = -1;
                            }
                        }
                        if (!isReplaying) {
                            processCommand(model);
                        }
                    }

                    vm.resume();
                } catch (VMDisconnectedException e) {
                    System.out.println("VM Déconnectée (Exception). Total steps: " + stepCount);
                    return;
                }
            }
        }
    }

    public void requestStep(ThreadReference thread) {
        EventRequestManager manager = vm.eventRequestManager();
        List<StepRequest> oldRequests = manager.stepRequests();
        for (StepRequest request : oldRequests) {
            if (request.thread().equals(thread)) {
                manager.deleteEventRequest(request);
            }
        }

        StepRequest stepRequest =
                vm.eventRequestManager().
                        createStepRequest(thread,
                                StepRequest.STEP_MIN,
                                StepRequest.STEP_INTO);

        stepRequest.addClassExclusionFilter("java.*");
        stepRequest.addClassExclusionFilter("javax.*");
        stepRequest.addClassExclusionFilter("sun.*");
        stepRequest.addClassExclusionFilter("jdk.*");

        stepRequest.enable();
    }

    public void setTargetStep(int target) {
        this.targetStep = target;
    }

    public int getStepCount() {
        return stepCount;
    }

    private void refreshModelState(DebugModel model) {
        try {
            ThreadReference thread = model.getEvent().thread();
            ContextData contextData = model.getContextData();

            if (thread.frameCount() > 0) {
                contextData.setCallStack(thread.frames());
                contextData.setCurrentFrame(thread.frame(0));
            }

            contextData.setCurrentMethodName(contextData.getCurrentFrame().location().method().name());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public BreakpointRequest setBreakPoint(String className, int lineNumber, DebugModel model) throws AbsentInformationException {
        for (ReferenceType targetClass : vm.allClasses()) {
            if (targetClass.name().equals(className)) {
                try {
                    List<Location> locations = targetClass.locationsOfLine(lineNumber);

                    if (locations != null && !locations.isEmpty()) {
                        Location location = locations.getFirst();

                        BreakpointRequest bpReq = vm.eventRequestManager().createBreakpointRequest(location);
                        model.getBreakpointData().addBreakpoint(bpReq);
                        bpReq.enable();
                        return bpReq;
                    } else {
                        System.out.println("Impossible de mettre un breakpoint à la ligne " + lineNumber + " : pas de code exécutable.");
                    }
                } catch (IndexOutOfBoundsException e) {
                    return null;
                }
            }
        }
        return null;
    }

    public void processCommand(DebugModel model) {
        Scanner sc = new Scanner(System.in);
        boolean keepWaiting = true;

        printJsonState(model);

        while (keepWaiting) {
            System.out.print("Command > ");
            try {
                String input = sc.nextLine();
                String[] parts = input.split(" ");
                String commandKey = parts[0].toLowerCase();

                keepWaiting = intepreter.execute(model, commandKey, parts);

                if (keepWaiting) {
                    printJsonState(model);
                }
            } catch (Exception e) {
                keepWaiting = false;
            }
        }
    }

    private void printJsonState(DebugModel model) {
        if (model.getContextData().getCurrentFrame() == null) return;

        ContextData contextData = model.getContextData();
        VariableData vars = model.getVariableData();
        StringBuilder json = new StringBuilder();

        json.append("JSON_STATE:{");

        try {
            StackFrame currentFrame = contextData.getCurrentFrame();
            Location loc = currentFrame.location();

            // Fichier et Ligne
            String className = loc.declaringType().name();
            json.append("\"filename\":\"").append(className).append("\",");
            json.append("\"line\":").append(loc.lineNumber()).append(",");
            json.append("\"stepTotal\":\"").append(stepCountTotal).append("\",");
            json.append("\"stepCount\":\"").append(stepCount).append("\",");

            String SOURCE_ROOT = "C:\\Users\\ewanl\\Documents\\COUR\\M2-2025-2026\\Logiciel\\DebbugJDI\\src";

            //Code Source
            json.append("\"sourceCode\":[");
            try {
                String fullPath = SOURCE_ROOT + "\\" + loc.sourcePath();
                List<String> lines = Files.readAllLines(Paths.get(fullPath));

                for (int i = 0; i < lines.size(); i++) {
                    String lineContent = lines.get(i);
                    lineContent = lineContent.replace("\\", "\\\\").replace("\"", "\\\"");

                    json.append("\"").append(lineContent).append("\"");
                    if (i < lines.size() - 1) json.append(",");
                }
            } catch (Exception e) {
                json.append("\"Erreur de lecture du fichier source : " + e.getMessage() + "\"");
            }
            json.append("],");

            // Stack
            json.append("\"stack\":[");
            if (contextData.getCallStack() != null) {
                for (int i = 0; i < contextData.getCallStack().size(); i++) {
                    var frame = contextData.getCallStack().get(i);
                    String safeMethodName = frame.location().method().name().replace("\\", "\\\\");
                    int lineNumber = frame.location().lineNumber();

                    json.append("{");
                    json.append("\"index\":").append(i).append(","); // Important pour le clic (frame 0, 1...)
                    json.append("\"method\":\"").append(safeMethodName).append("\",");
                    json.append("\"line\":").append(lineNumber);
                    json.append("}");

                    if (i < contextData.getCallStack().size() - 1) json.append(",");
                }
            }
            json.append("],");

            // Variables
            json.append("\"variables\":[");

            try {
                Map<LocalVariable, Value> visibleVars = currentFrame.getValues(currentFrame.visibleVariables());
                int count = 0;
                for (Map.Entry<LocalVariable, Value> entry : visibleVars.entrySet()) {
                    json.append(getVariableValue(entry.getKey().name(), entry.getValue()));

                    if (count < visibleVars.size() - 1) json.append(",");
                    count++;
                }
            } catch (Exception e) {
            }
            json.append("],");

            // Breakpoints
            json.append("\"breakpoints\":[");
            if (model.getBreakpointData().getBreakpoints() != null) {
                var bpList = model.getBreakpointData().getBreakpoints();
                for (int i = 0; i < bpList.size(); i++) {
                    BreakpointRequest bpReq = bpList.get(i);
                    int lineNumber = bpReq.location().lineNumber();
                    json.append(lineNumber);
                    if (i < bpList.size() - 1) json.append(",");
                }
            }
            json.append("],");

            // Variables
            json.append("\"variableHistory\":{");
            if (model.getContextData().getCurrentHistoryVariable() != null && !model.getContextData().getCurrentHistoryVariable().isEmpty()) {
                var vhList = model.getContextData().getCurrentHistoryVariable();
                json.append("\"name\":\"").append(vhList.getFirst().getName()).append("\",");
                json.append("\"histories\":[");
                for (int i = 0; i < vhList.size(); i++) {
                    ValueRecord vhrec = vhList.get(i);
                    json.append("{");
                    json.append("\"step\":").append(vhrec.getStep()).append(",");
                    json.append("\"name\":\"").append(vhrec.getName()).append("\",");

                    String rawValue = vhrec.getValue();
                    String safeValue = (rawValue == null) ? "null" : rawValue.replace("\\", "\\\\").replace("\"", "'");
                    json.append("\"value\":\"").append(safeValue).append("\",");

                    json.append("\"class\":\"").append(vhrec.get_class()).append("\",");
                    json.append("\"method\":\"").append(vhrec.get_method()).append("\"");
                    json.append("}");
                    if (i < vhList.size() - 1) json.append(",");
                }
                json.append("]");
            }
            json.append("},");

            //Call Method
            json.append("\"methodHistory\":[");

            MethodHistory methodHistoryObj = model.getContextData().getCurrentHistoryMethodCall();

            if (methodHistoryObj != null) {
                Map<String, List<MethodRecord>> map = methodHistoryObj.getAllhistoryMethod();

                int methodCount = 0;
                for (Map.Entry<String, List<MethodRecord>> entry : map.entrySet()) {
                    String methodName = entry.getKey();
                    List<MethodRecord> records = entry.getValue();

                    json.append("{");
                    json.append("\"name\":\"").append(methodName).append("\",");
                    json.append("\"histories\":[");

                    for (int i = 0; i < records.size(); i++) {
                        MethodRecord rec = records.get(i);
                        json.append("{");
                        json.append("\"step\":").append(rec.getStep()).append(",");
                        json.append("\"nameMethod\":\"").append(rec.getNameMethod()).append("\"");
                        json.append("}");

                        if (i < records.size() - 1) json.append(",");
                    }
                    json.append("]}");
                    if (methodCount < map.size() - 1) json.append(",");
                    methodCount++;
                }
            }
            json.append("]");


        } catch (Exception e) {
            // Ignorer
        }

        json.append("}");
        System.out.println(json);
    }

    private String getVariableValue(String name, Value value) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"name\":\"").append(name).append("\",");

        if (value == null) {
            sb.append("\"value\":\"null\",");
            sb.append("\"type\":\"null\"");
        } else {
            String valStr = value.toString().replace("\"", "'").replace("\\", "\\\\");
            sb.append("\"value\":\"").append(valStr).append("\",");
            sb.append("\"type\":\"").append(value.type().name()).append("\"");

            if (value instanceof ObjectReference) {
                ObjectReference objRef = (ObjectReference) value;
                sb.append(",\"children\":[");
                try {
                    Map<Field, Value> fields = objRef.getValues(objRef.referenceType().visibleFields());
                    int i = 0;
                    for (Map.Entry<Field, Value> entry : fields.entrySet()) {
                        sb.append(getVariableValue(entry.getKey().name(), entry.getValue()));

                        if (i < fields.size() - 1) sb.append(",");
                        i++;
                    }
                } catch (Exception e) {
                }
                sb.append("]");
            }
        }
        sb.append("}");
        return sb.toString();
    }

    public VirtualMachine getVM() {
        return this.vm;
    }

    public Event getEvent() {
        return this.currentEvent;
    }

    public MethodHistory getMethodHistory() {
        return methodHistory;
    }

    public VariableHistory getVariableHistory() {
        return variableHistory;
    }

    private void recordVariables(ThreadReference thread) {
        try {
            if (!thread.isSuspended()) {
                return;
            }
            if (thread.frameCount() > 0) {
                StackFrame frame = thread.frame(0);
                Location loc = frame.location();
                String className = loc.declaringType().name();
                String methodName = loc.method().name();

                List<LocalVariable> visibleVars = frame.visibleVariables();
                Map<LocalVariable, Value> values = frame.getValues(visibleVars);

                for (Map.Entry<LocalVariable, Value> entry : values.entrySet()) {
                    LocalVariable var = entry.getKey();
                    Value value = entry.getValue();
                    String valueString = (value != null) ? value.toString() : "null";

                    variableHistory.updateVariable(className, methodName, var.name(), valueString, stepCount);
                }
            }
        } catch (AbsentInformationException e) {
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void recordMethod(ThreadReference thread) {
        try {
            if (!thread.isSuspended()) {
                return;
            }
            if (thread.frameCount() > 0) {
                StackFrame frame = thread.frame(0);
                Location loc = frame.location();

                String methodName = loc.method().name();

                methodHistory.updateMethod(methodName, stepCount);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}