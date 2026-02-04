package dbg.model.variable;

public class ValueRecord {
    private int step;
    private String value;
    private String _class;
    private String _method;
    private String name;
    public ValueRecord(int step, String value, String aClass, String method, String name) {
        this.step = step;
        this.value = value;
        _class = aClass;
        _method = method;
        this.name = name;
    }

    public int getStep() {
        return step;
    }

    public void setStep(int step) {
        this.step = step;
    }

    public String get_class() {
        return _class;
    }

    public void set_class(String _class) {
        this._class = _class;
    }

    public String get_method() {
        return _method;
    }

    public void set_method(String _method) {
        this._method = _method;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
