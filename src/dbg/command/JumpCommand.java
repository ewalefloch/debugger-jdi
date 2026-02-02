package dbg.command;

import dbg.ScriptableDebugger;
import dbg.model.DebugModel;

public class JumpCommand implements Command{
    private final ScriptableDebugger scriptableDebugger;

    public JumpCommand(ScriptableDebugger scriptableDebugger) {
        this.scriptableDebugger = scriptableDebugger;
    }

    @Override
    public void execute(DebugModel model, String[] args) {
        if (args.length <2 )return;

        try {
            int targetStep = Integer.parseInt(args[1]);
            int currentStep = scriptableDebugger.getStepCount();

            System.out.println("Time Travel: Saut vers le step " + targetStep + " (Actuel: " + currentStep + ")");
            if (targetStep > currentStep){
                System.out.println("vers le passé : Step " + currentStep + " -> " + targetStep);
                scriptableDebugger.setTargetStep(targetStep);
            }else if(targetStep < currentStep){
                System.out.println("vers le futtur : Step " + currentStep + " -> " + targetStep);
                scriptableDebugger.setTargetStep(targetStep);
                scriptableDebugger.restart();
            }else {
                System.out.println("déja arrivé");
            }

        }catch (Exception e){
            System.out.println("Erreur step");
        }
    }

    @Override
    public boolean keepWaiting() {
        return false;
    }
}
