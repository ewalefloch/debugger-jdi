package dbg.model;

public class ValueRecord {
    private int step;
    private String value;
    private String _class;
    private String _method;

    public ValueRecord(int step, String value, String aClass, String method) {
        this.step = step;
        this.value = value;
        _class = aClass;
        _method = method;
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
}
