package coursach;

import coursach.core.DataRecord;
import coursach.polling.Settings;
import coursach.polling.PollingService;
import coursach.polling.PollingService.Status;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
public class PollingController {
    private final PollingService service;

    public PollingController(PollingService service) {
        this.service = service;
    }

    @PostMapping("/polling/start")
    public Status start(@RequestBody(required = false) Settings.Request request) throws IOException {
        return service.start(request);
    }

    @PostMapping("/polling/stop")
    public Status stop() {
        return service.stop();
    }

    @GetMapping("/polling/status")
    public Status status() {
        return service.status();
    }

    @GetMapping("/data")
    public List<DataRecord> data(@RequestParam(required = false) String source) throws IOException {
        return service.data(source);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> badRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> conflict(IllegalStateException e) {
        return Map.of("error", e.getMessage());
    }
}
