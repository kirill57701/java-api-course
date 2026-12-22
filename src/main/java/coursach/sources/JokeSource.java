package coursach.sources;

import coursach.core.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.Map;

public class JokeSource implements ApiSource {
    private final ApiHttpClient cli;

    public JokeSource(ApiHttpClient cli) {this.cli = cli;}

    @Override
    public String name() { return "jokes"; }

    @Override
    public Map<String, String> defPrm() {
        return Map.of("type", "single", "lang", "en", "safe-mode", "");
    }

    @Override
    public void validate(Map<String, String> prm) {
        String type = prm.get("type");
        if (!"single".equals(type) && !"twopart".equals(type)) {
            throw new IllegalArgumentException("Expected single or twopart");
        }
    }

    @Override
    public DataRecord fetch(Map<String, String> prm) throws IOException, InterruptedException {
        JsonNode json = cli.get("https://v2.jokeapi.dev/joke/Programming", prm);
        return parse(json);
    }

    private DataRecord parse(JsonNode json) throws ApiExcept {
        if (json.path("error").asBoolean()) {
            throw new ApiExcept("JokeAPI: " + json.path("message").asText());
        }
        String joke = json.path("type").asText().equals("single")
                ? json.path("joke").asText()
                : json.path("setup").asText() + " " + json.path("delivery").asText();
        if (joke.isBlank()) throw new ApiExcept("no out in jokes");
        return new DataRecord(name(),"program joke", joke);
    }
}
