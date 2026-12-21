package coursach.config;

import coursach.core.*;
import coursach.sources.*;
import coursach.storage.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.util.List;

public class AppFactory {
    public static Aggregator aggregator() {
        ApiHttpClient cli = new ApiHttpClient(HttpClient.newHttpClient(), new ObjectMapper());
        return new Aggregator(List.of(new WeatherSource(cli), new JokeSource(cli), new BooksSource(cli)));
    }

    public static Storage storage(String fmt, Path pth) {
        if (fmt.equals("json")) {
            return new JsonStorage(pth, new ObjectMapper());
        } else if (fmt.equals("csv")) {
            return new CsvStorage(pth, new CsvMapper());
        } else {
            throw new IllegalArgumentException("json or csv need");
        }
    }
}
