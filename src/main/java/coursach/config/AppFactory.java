package coursach.config;

import coursach.core.*;
import coursach.sources.*;
import coursach.storage.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ScheduledThreadPoolExecutor;

@Configuration
public class AppFactory {
    @Bean
    ApiHttpClient client(ObjectMapper json) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        return new ApiHttpClient(http, json);
    }

    @Bean
    public Aggregator aggregator(ApiHttpClient cli) {
        return new Aggregator(List.of(new WeatherSource(cli), new JokeSource(cli), new BooksSource(cli)));
    }

    @Bean(destroyMethod = "shutdown")
    ScheduledThreadPoolExecutor pool() {
        var pool = new ScheduledThreadPoolExecutor(1);
        pool.setRemoveOnCancelPolicy(true);
        return pool;
    }

    public Storage storage(String fmt, Path pth) {
        if (fmt.equals("json")) return new JsonStorage(pth, new ObjectMapper());
        if (fmt.equals("csv")) return new CsvStorage(pth, new CsvMapper());
        throw new IllegalArgumentException("Expected json or csv");
    }
}
