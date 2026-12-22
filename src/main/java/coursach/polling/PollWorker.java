package coursach.polling;

import coursach.core.Aggregator;
import coursach.core.ApiExcept;
import coursach.core.DataRecord;
import coursach.storage.Storage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.List;

@Component
public class PollWorker {
    private static final Logger log = LoggerFactory.getLogger(PollWorker.class);
    private final Aggregator aggregator;

    public PollWorker(Aggregator aggregator) {
        this.aggregator = aggregator;
    }

    public void poll(Task task, Storage storage) {
        String result = "ERROR";
        log.info("[START] {} {}", task.source(), task.params());
        try {
            DataRecord row = aggregator.fetch(task.source(), task.params());
            storage.save(List.of(row), true);
            result = "OK";
        } catch (HttpTimeoutException e) {
            result = "TIMEOUT";
        } catch (ApiExcept e) {
            result = "API_ERROR " + e.getMessage();
        } catch (IOException e) {
            result = "IO_ERROR " + e.getMessage();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            result = "INTERRUPTED";
        } catch (IllegalArgumentException e) {
            result = "INVALID_REQUEST " + e.getMessage();
        } finally {
            log.info("[END] {} {} {}", task.source(), task.params(), result.replaceAll("\\R", " "));
        }
    }
}
