package dbg.model.breakpoint;

import com.sun.jdi.request.BreakpointRequest;
import java.util.ArrayList;
import java.util.List;

public class BreakpointData {
    private List<BreakpointRequest> breakpoints;

    public BreakpointData() {
        this.breakpoints = new ArrayList<>();
    }

    public List<BreakpointRequest> getBreakpoints() { return breakpoints; }
    public void setBreakpoints(List<BreakpointRequest> breakpoints) { this.breakpoints = breakpoints; }

    public void addBreakpoint(BreakpointRequest bp) {
        this.breakpoints.add(bp);
    }
}