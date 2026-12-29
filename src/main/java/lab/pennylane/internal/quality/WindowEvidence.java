package lab.pennylane.internal.quality;

import java.util.*;
import lab.pennylane.internal.quality.DuplicationMetrics.Op;

/** Package bridge to the frozen bounded detector, preserving its witnesses. */
public final class WindowEvidence {
    public final Map<List<Op>,Boolean> matches=new LinkedHashMap<>();
    public final Map<String,String> partner=new HashMap<>();
    public final DuplicationMetrics.Counts counts;
    public WindowEvidence(List<List<Op>> segments) {
        counts=DuplicationMetrics.measure(segments,0,true,matches,partner);
    }
}
