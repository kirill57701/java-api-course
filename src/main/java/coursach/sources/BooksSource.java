package coursach.sources;

import coursach.core.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.Map;

public class BooksSource implements ApiSource {
    private final ApiHttpClient cli;

    public BooksSource(ApiHttpClient cli) {this.cli = cli;}

    @Override
    public String name() { return "books"; }

    @Override
    public Map<String, String> defPrm() {
        return Map.of("title", "Java", "limit", "1");
    }

    @Override
    public void validate(Map<String, String> prm) {
        if (prm.getOrDefault("title", "").isBlank() || !prm.getOrDefault("limit", "1").matches("[1-9][0-9]?")) {
            throw new IllegalArgumentException("Expected title and optional limit (1-99)");
        }
    }

    @Override
    public DataRecord fetch(Map<String, String> prm) throws IOException, InterruptedException {
        JsonNode json = cli.get("https://openlibrary.org/search.json", prm);
        return parse(json);
    }

    private DataRecord parse(JsonNode json) throws ApiExcept {
        JsonNode book = json.path("docs").path(0);
        if (book.path("title").asText("").isBlank()) throw new ApiExcept("no books in open lib");
        return new DataRecord(name(), book.path("title").asText(), book.path("author_name").path(0).asText("author not found"));
    }
}
