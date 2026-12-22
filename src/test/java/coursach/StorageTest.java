package coursach;

import coursach.config.AppFactory;
import coursach.core.DataRecord;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class StorageTest {
    @ParameterizedTest
    @ValueSource(strings = {"csv", "json"})
    void concurrentAppend(String format, @TempDir Path dir) throws Exception {
        var file = new AppFactory().storage(format, dir.resolve("test." + format));
        assertTrue(file.load().isEmpty());
        var pool = Executors.newFixedThreadPool(4);
        var tasks = new ArrayList<Future<DataRecord>>();
        try {
            for (int i = 0; i < 12; i++) {
                var row = new DataRecord("jokes", "Тест", "a, \"b\"\n" + i);
                tasks.add(pool.submit(() -> {
                    file.save(List.of(row), true);
                    return row;
                }));
            }
            var expected = new ArrayList<DataRecord>();
            for (var task : tasks) expected.add(task.get(5, TimeUnit.SECONDS));
            assertTrue(file.load().containsAll(expected));
            assertEquals(12, file.load().size());
            file.save(List.of(), false);
            assertTrue(file.load().isEmpty());
        } finally {
            pool.shutdownNow();
        }
    }
}
