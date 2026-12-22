package coursach.storage;

import coursach.core.DataRecord;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class JsonStorage extends FileStorage {
    private final ObjectMapper map;
    public JsonStorage(Path pth, ObjectMapper map) {
        super(pth);
        this.map = map;
    }

    @Override
    protected List<DataRecord> read(Path pth) throws IOException {
        List<DataRecord> rows = map.readValue(pth.toFile(), new TypeReference<>() {});
        if (rows == null) throw new IOException("Expected a JSON array");
        return rows;
    }

    @Override
    protected void write(Path pth, List<DataRecord> rows) throws IOException {
        map.writeValue(pth.toFile(), rows);
    }
}
