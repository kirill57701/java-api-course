package coursach.sources;

import coursach.core.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;

public class WeatherSource implements ApiSource {
    private final ApiHttpClient cli;

    public WeatherSource(ApiHttpClient cli) {
        this.cli = cli;
    }

    public String name() { return "weather"; }

    public Map<String, String> defPrm() {
        return Map.of("latitude", "52.52", "longitude", "13.41", "current", "temperature_2m");
    }

    public DataRecord fetch(Map<String, String> prm) throws IOException, InterruptedException {
        JsonNode json = cli.get("https://api.open-meteo.com/v1/forecast", prm);
        JsonNode temp = json.path("current").path("temperature_2m");
        if (temp.isMissingNode()) throw new ApiException("No temp");
        return new DataRecord(name(), prm.toString(),
                "temp: " + prm.get("latitude") + ", " + prm.get("longitude"),
                temp.asText() + " °C", Instant.now().toString());
    }
}
