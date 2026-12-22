package coursach;

import com.fasterxml.jackson.databind.ObjectMapper;
import coursach.core.ApiHttpClient;
import coursach.polling.Settings;
import coursach.polling.PollingService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "logging.file.name=target/test.log")
@AutoConfigureMockMvc
class PollingTest {
    @TempDir static Path dir;
    @Autowired MockMvc mvc;
    @Autowired PollingService service;
    @Autowired Settings defaults;
    @MockitoBean ApiHttpClient client;

    @DynamicPropertySource
    static void file(DynamicPropertyRegistry registry) {
        registry.add("polling.path", () -> dir.resolve("results").toString());
    }

    @BeforeEach
    void responses() throws Exception {
        var mapper = new ObjectMapper();
        when(client.get(contains("open-meteo"), anyMap()))
                .thenReturn(mapper.readTree("{\"current\":{\"temperature_2m\":3.5}}"));
        when(client.get(contains("openlibrary"), anyMap()))
                .thenReturn(mapper.readTree("{\"docs\":[{\"title\":\"Java\",\"author_name\":[\"Kim\"]}]}"));
        when(client.get(contains("jokeapi"), anyMap()))
                .thenReturn(mapper.readTree("{\"type\":\"single\",\"joke\":\"Hello\"}"));
    }

    @AfterEach
    void cleanup() {
        service.stop();
    }

    @Test
    void defaultsAndConflict() throws Exception {
        assertEquals(3, defaults.sources().size());
        defaults.sources().values().forEach(sets -> assertEquals(2, sets.size()));
        mvc.perform(post("/polling/start")).andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(true)).andExpect(jsonPath("$.n").value(3));
        mvc.perform(post("/polling/start")).andExpect(status().isConflict());
        mvc.perform(get("/polling/status")).andExpect(jsonPath("$.t").value(60));
        await().atMost(Duration.ofSeconds(10)).until(() -> service.data(null).size() == 6);
        mvc.perform(post("/polling/stop")).andExpect(jsonPath("$.running").value(false));
        mvc.perform(get("/data")).andExpect(jsonPath("$.length()").value(6));
        mvc.perform(get("/data?source=weather")).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].inp").value("weather")).andExpect(jsonPath("$[0].val").value("3.5 °C"));
        mvc.perform(get("/data?source=books")).andExpect(jsonPath("$[0].txt").value("Java"))
                .andExpect(jsonPath("$[0].val").value("Kim"));
        mvc.perform(get("/data?source=jokes")).andExpect(jsonPath("$[0].val").value("Hello"));
        mvc.perform(get("/data?source=unknown")).andExpect(status().isBadRequest());
    }

    @Test
    void overrideAndAppend() throws Exception {
        for (int i = 1; i <= 2; i++) {
            String body = """
                    {"n":1,"format":"csv","mode":"%s","sources":{"books":[{"title":"Go"}]}}
                    """.formatted(i == 1 ? "new" : "append");
            mvc.perform(post("/polling/start").contentType("application/json").content(body))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.sources[0]").value("books"));
            int expected = i;
            await().atMost(Duration.ofSeconds(8)).until(() -> service.data(null).size() == expected);
            service.stop();
        }
        verify(client, times(2)).get(contains("openlibrary"), eq(Map.of("title", "Go")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"n\":0}", "{\"t\":-1}", "{\"format\":\"xml\"}", "{\"mode\":\"add\"}",
            "{\"unknown\":1}", "{\"sources\":{}}", "{\"sources\":{\"cats\":[]}}",
            "{\"sources\":{\"books\":[{\"title\":\"Go\"},{\"title\":\"Go\"}]}}",
            "{\"sources\":{\"jokes\":[{\"type\":\"bad\"}]}}",
            "{\"sources\":{\"weather\":[{\"latitude\":\"95\"}]}}"})
    void rejectsBadParameters(String body) throws Exception {
        mvc.perform(post("/polling/start").contentType("application/json").content(body))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }
}
