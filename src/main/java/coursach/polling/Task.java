package coursach.polling;

import java.util.Map;

public record Task(String source, Map<String, String> params) {
    public Task {
        params = Map.copyOf(params);
    }
}
