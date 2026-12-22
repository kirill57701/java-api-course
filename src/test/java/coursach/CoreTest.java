package coursach;

import com.fasterxml.jackson.databind.ObjectMapper;
import coursach.core.*;
import coursach.polling.PollWorker;
import coursach.polling.Task;
import coursach.sources.*;
import coursach.storage.Storage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.IOException;
import java.net.http.*;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CoreTest {
    private final ObjectMapper json = new ObjectMapper();
    @Mock HttpResponse<String> response;

    @Test
    void httpStatusAndEncoding() throws Exception {
        var http = mock(HttpClient.class);
        var request = ArgumentCaptor.forClass(HttpRequest.class);
        when(http.send(request.capture(), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(response);
        when(response.statusCode()).thenReturn(200, 500);
        when(response.body()).thenReturn("{\"ok\":true}");
        var client = new ApiHttpClient(http, json);
        String url = "https://example.org";
        assertTrue(client.get(url, Map.of("name", "a&b")).get("ok").asBoolean());
        assertEquals("name=a%26b", request.getValue().uri().getRawQuery());
        assertThrows(ApiExcept.class, () -> client.get(url, Map.of()));
    }

    @Test
    void mappingErrorsAndTwoPartJoke() throws Exception {
        var client = mock(ApiHttpClient.class);
        var aggregator = new Aggregator(List.of(new WeatherSource(client),
                new JokeSource(client), new BooksSource(client)));
        when(client.get(anyString(), anyMap())).thenReturn(
                json.readTree("{\"type\":\"twopart\",\"setup\":\"a\",\"delivery\":\"b\"}"), json.readTree("{}"));
        assertEquals("a b", aggregator.fetch("jokes", Map.of()).val());
        for (String name : List.of("weather", "books", "jokes")) {
            assertThrows(ApiExcept.class, () -> aggregator.fetch(name, Map.of()));
        }
    }

    @Test
    void stageOneCollect() throws Exception {
        var client = mock(ApiHttpClient.class);
        var aggregator = new Aggregator(List.of(new WeatherSource(client),
                new JokeSource(client), new BooksSource(client)));
        when(client.get(anyString(), anyMap())).thenReturn(
                json.readTree("{\"current\":{\"temperature_2m\":5}}"),
                json.readTree("{\"type\":\"single\",\"joke\":\"Test\"}"),
                json.readTree("{\"docs\":[{\"title\":\"Java\"}]}"));
        var names = List.of("weather", "jokes", "books");
        assertEquals(names, aggregator.collect(names).stream().map(DataRecord::inp).toList());
    }

    @Test
    void errorsDoNotCancelFuturePolls() throws Exception {
        var aggregator = mock(Aggregator.class);
        var storage = mock(Storage.class);
        var task = new Task("books", Map.of("title", "Java"));
        var worker = new PollWorker(aggregator);
        when(aggregator.fetch(task.source(), task.params())).thenThrow(
                new HttpTimeoutException("timeout"), new ApiExcept("500"),
                new IOException("error"), new InterruptedException());
        try {
            for (int i = 0; i < 4; i++) worker.poll(task, storage);
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
        verifyNoInteractions(storage);
    }
}
