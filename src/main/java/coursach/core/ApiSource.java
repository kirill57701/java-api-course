package coursach.core;

import java.io.IOException;
import java.util.Map;

public interface ApiSource {
    String name();
    Map<String, String> defPrm();
    DataRecord fetch(Map<String, String> prm) throws IOException, InterruptedException;
}
