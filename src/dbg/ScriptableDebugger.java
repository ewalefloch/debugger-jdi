package dbg;

import com.sun.jdi.*;
import com.sun.jdi.connect.Connector;
import com.sun.jdi.connect.IllegalConnectorArgumentsException;
import com.sun.jdi.connect.LaunchingConnector;
import com.sun.jdi.connect.VMStartException;
import com.sun.jdi.event.*;
import com.sun.jdi.request.BreakpointRequest;
import com.sun.jdi.request.ClassPrepareRequest;
import com.sun.jdi.Location;
import dbg.command.*;
import dbg.log.Logger;
import dbg.model.ContextData;
import dbg.model.DebugModel;
import dbg.model.VariableData;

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
            startDebugger();
        } catch (IOException e) {
            e.printStackTrace();
        } catch (IllegalConnectorArgumentsException e) {
            e.printStackTrace();
        } catch (VMStartException e) {
            e.printStackTrace();
            System.out.println(e.toString());
        } catch (VMDisconnectedException e) {
            Logger.log("Virtual Machine is disconnected: " + e.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void enableClassPrepareRequest(VirtualMachine vm) {
        ClassPrepareRequest classPrepareRequest = vm.eventRequestManager().createClassPrepareRequest();
        classPrepareRequest.addClassFilter(debugClass.getName());
        classPrepareRequest.enable();
    }

    public void startDebugger() throws VMDisconnectedException, InterruptedException, AbsentInformationException {
        // On instancie le modèle UNE SEULE FOIS au début
        DebugModel model = new DebugModel();

        EventSet eventSet = null;
        intepreter = new Intepreter(this);

        while ((eventSet = vm.eventQueue().remove()) != null) {
            for (Event event : eventSet) {

                if (event instanceof VMDisconnectEvent) {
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
                    // On passe le modèle pour enregistrer les breakpoints dedans
                    setBreakPoint(debugClass.getName(), 6, model);
                }

                if (event instanceof StepEvent) {
                    vm.eventRequestManager().deleteEventRequest(event.request());
                }

                if (event instanceof LocatableEvent) {
                    currentEvent = event;

                    model.setContext(vm, (LocatableEvent) currentEvent);

                    refreshModelState(model);

                    processCommand(model);
                }

                if (event instanceof BreakpointEvent) {
                    BreakpointRequest bpReq = (BreakpointRequest) event.request();
                    if (bpReq.getProperty("break-once") != null) {
                        vm.eventRequestManager().deleteEventRequest(bpReq);
                    }
                }
                vm.resume();
            }
        }
    }

    private void refreshModelState(DebugModel model) {
        try {
            ThreadReference thread = model.getEvent().thread();
            ContextData contextData = model.getContextData();
            VariableData variableData = model.getVariableData();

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
                    Location location = targetClass.locationsOfLine(lineNumber).get(0);
                    BreakpointRequest bpReq = vm.eventRequestManager().createBreakpointRequest(location);

                    model.getBreakpointData().addBreakpoint(bpReq);

                    bpReq.enable();
                    return bpReq;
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
            json.append("]");

        } catch (Exception e) {
            // Ignorer
        }

        json.append("}");
        System.out.println(json.toString());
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
}