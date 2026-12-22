package coursach.polling;

import coursach.config.AppFactory;
import coursach.core.Aggregator;
import coursach.core.DataRecord;
import coursach.storage.Storage;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

@Service
public class PollingService {
    public record Status(boolean running, Set<String> sources, int n, int t, String format) {}

    private final Settings defaults;
    private final AppFactory factory;
    private final Aggregator aggregator;
    private final PollScheduler scheduler;
    private final PollWorker worker;
    private Settings current;
    private Storage storage;
    private boolean running;

    public PollingService(Settings defaults, AppFactory factory, Aggregator aggregator,
                          PollScheduler scheduler, PollWorker worker) {
        this.defaults = defaults;
        this.factory = factory;
        this.aggregator = aggregator;
        this.scheduler = scheduler;
        this.worker = worker;
        current = defaults;
        storage = open(defaults);
    }

    private Storage open(Settings settings) {
        Path path = Path.of(settings.path() + "." + settings.format());
        return factory.storage(settings.format(), path);
    }

    public synchronized Status start(Settings.Request request) throws IOException {
        if (running) throw new IllegalStateException("Polling already started");
        Settings settings = defaults.apply(request);
        List<Task> tasks = validate(settings);
        Storage file = open(settings);
        // new очищает файл только при запуске. Каждый опрос дописывает одну запись.
        file.save(List.of(), settings.mode().equals("append"));
        scheduler.start(settings.n(), settings.t(), tasks, task -> worker.poll(task, file));
        storage = file;
        current = settings;
        running = true;
        return status();
    }

    private List<Task> validate(Settings settings) {
        if (settings.n() < 1 || settings.t() < 1 || settings.sources().isEmpty()) {
            throw new IllegalArgumentException("Expected positive n, t and at least one source");
        }
        if (!Set.of("new", "append").contains(settings.mode())) {
            throw new IllegalArgumentException("Expected new or append");
        }
        Set<Task> tasks = new LinkedHashSet<>();
        settings.sources().forEach((name, sets) -> {
            var source = aggregator.source(name);
            if (sets == null || sets.isEmpty()) throw new IllegalArgumentException("No parameters for " + name);
            for (var params : sets) {
                validateParams(params);
                source.validate(params);
                if (!tasks.add(new Task(name, params))) {
                    throw new IllegalArgumentException("Duplicate task for " + name);
                }
            }
        });
        return List.copyOf(tasks);
    }

    private void validateParams(Map<String, String> params) {
        if (params == null || params.isEmpty()) throw new IllegalArgumentException("Empty parameters");
        params.forEach((key, value) -> {
            if (key.isBlank() || value == null || key.matches("(?s).*\\R.*") || value.matches("(?s).*\\R.*")) {
                throw new IllegalArgumentException("Invalid query parameter");
            }
        });
    }

    public synchronized Status stop() {
        scheduler.stop();
        running = false;
        return status();
    }

    public synchronized Status status() {
        return new Status(running, running ? current.sources().keySet() : Set.of(),
                current.n(), current.t(), current.format());
    }

    public synchronized List<DataRecord> data(String source) throws IOException {
        if (source == null) return storage.load();
        aggregator.source(source);
        return storage.load().stream().filter(row -> source.equals(row.inp())).toList();
    }
}
