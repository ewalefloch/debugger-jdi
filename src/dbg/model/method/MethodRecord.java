package dbg.model.method;

public class MethodRecord {
    private int step;
    private String nameMethod;

    public MethodRecord(String nameMethod,int step) {
        this.step = step;
        this.nameMethod = nameMethod;
    }

    public int getStep() {
        return step;
    }

    public String getNameMethod() {
        return nameMethod;
    }
}
