package coursach.storage;

import coursach.core.DataRecord;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class JsonStorage implements Storage {
    private final Path pth;
    private final ObjectMapper map;

    public JsonStorage(Path pth, ObjectMapper map) {
        this.pth = pth;
        this.map = map;
    }

    public List<DataRecord> load() throws IOException {
        if (!Files.exists(pth)) return new ArrayList<>();
        return map.readValue(pth.toFile(), new TypeReference<>() {});
    }

    public void save(List<DataRecord> recs, boolean append) throws IOException {
        List<DataRecord> all = append ? load() : new ArrayList<>();
        all.addAll(recs);
        map.writeValue(pth.toFile(), all);
    }
}
