package coursach.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

public class ApiHttpClient {
    private final HttpClient http;
    private final ObjectMapper json;

    public ApiHttpClient(HttpClient http, ObjectMapper json) {
        this.http = http;
        this.json = json;
    }

    public JsonNode get(String url, Map<String, String> prm) throws IOException, InterruptedException {
        List<String> params = new ArrayList<>();
        for (var e : prm.entrySet()) {
            String key = encode(e.getKey());
            if (e.getValue().isEmpty()) {
                params.add(key);
            } else {
                params.add(key + "=" + encode(e.getValue()));
            }
        }
        String param = String.join("&", params);
        URI uri = URI.create(url + (param.isEmpty() ? "" : "?" + param));
        HttpRequest req = HttpRequest.newBuilder(uri).header("User-Agent", "CourseAggregator/1.0").timeout(Duration.ofSeconds(15)).GET().build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() == 200) {
            JsonNode body = json.readTree(resp.body());
            if (!body.isObject()) throw new ApiExcept("Expected a JSON object");
            return body;
        } else {
            throw new ApiExcept("HTTP " + resp.statusCode() + " from " + uri);
        }
    }
    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
