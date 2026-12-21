package coursach.config;

import coursach.core.Aggregator;
import coursach.core.ApiHttpClient;
import coursach.sources.BooksSource;
import coursach.sources.JokeSource;
import coursach.sources.WeatherSource;
import coursach.storage.CsvStorage;
import coursach.storage.JsonStorage;
import coursach.storage.Storage;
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
            throw new IllegalArgumentException("Формат должен быть json или csv");
        }
    }
}
