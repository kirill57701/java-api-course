package coursach.core;

import java.io.IOException;
import java.util.*;

public class Aggregator {
    private final Map<String, ApiSource> sours = new HashMap<>();
    public Aggregator(List<ApiSource> sours) {
        for (ApiSource s : sours) this.sours.put(s.name(), s);
    }
    public List<DataRecord> collect(List<String> names) throws IOException, InterruptedException {
        List<DataRecord> recs = new ArrayList<>();
        for (String n : names) {
            ApiSource s = sours.get(n);
            if (s == null) throw new IllegalArgumentException("api not found: " + n);
            recs.add(s.fetch(s.defPrm()));
        }
        return recs;
    }
}
