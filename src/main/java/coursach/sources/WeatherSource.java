package coursach.sources;

import coursach.core.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.Map;

public class WeatherSource implements ApiSource {
    private final ApiHttpClient cli;

    public WeatherSource(ApiHttpClient cli) {
        this.cli = cli;
    }

    @Override
    public String name() { return "weather"; }

    @Override
    public Map<String, String> defPrm() {
        return Map.of("latitude", "52.52", "longitude", "13.41", "current", "temperature_2m");
    }

    @Override
    public void validate(Map<String, String> prm) {
        coordinate(prm.get("latitude"), 90);
        coordinate(prm.get("longitude"), 180);
        if (!"temperature_2m".equals(prm.get("current"))) {
            throw new IllegalArgumentException("Expected current=temperature_2m");
        }
    }

    private void coordinate(String value, int limit) {
        if (value == null || !value.matches("-?[0-9]+([.][0-9]+)?") || Math.abs(Double.parseDouble(value)) > limit) {
            throw new IllegalArgumentException("Invalid coordinate");
        }
    }

    @Override
    public DataRecord fetch(Map<String, String> prm) throws IOException, InterruptedException {
        JsonNode json = cli.get("https://api.open-meteo.com/v1/forecast", prm);
        return parse(json, prm);
    }

    private DataRecord parse(JsonNode json, Map<String, String> prm) throws ApiExcept {
        JsonNode temp = json.path("current").path("temperature_2m");
        if (!temp.isNumber()) throw new ApiExcept("No temp");
        return new DataRecord(name(), "temp: " + prm.get("latitude") + ", " + prm.get("longitude"), temp.asText() + " " + json.path("current_units").path("temperature_2m").asText("°C"));
    }
}
