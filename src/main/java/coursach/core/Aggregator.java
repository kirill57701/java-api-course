package coursach.core;

import java.io.IOException;
import java.util.*;

public class Aggregator {
    private final Map<String, ApiSource> sources = new HashMap<>();

    public Aggregator(List<ApiSource> sources) {
        for (ApiSource s : sources) this.sources.put(s.name(), s);
    }

    public ApiSource source(String name) {
        ApiSource s = sources.get(name);
        if (s == null) throw new IllegalArgumentException("Unknown API: " + name);
        return s;
    }

    public DataRecord fetch(String name, Map<String, String> prm) throws IOException, InterruptedException {
        return source(name).fetch(prm);
    }

    public List<DataRecord> collect(List<String> names) throws IOException, InterruptedException {
        List<DataRecord> recs = new ArrayList<>();
        for (String name : names) {
            ApiSource s = source(name);
            recs.add(s.fetch(s.defPrm()));
        }
        return recs;
    }
}
