package coursach.storage;

import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import coursach.core.DataRecord;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public class CsvStorage implements Storage {
    private final Path pth;
    private final CsvMapper map;
    private final CsvSchema sch;
    public CsvStorage(Path pth, CsvMapper map) {
        this.pth = pth;
        this.map = map;
        this.sch = map.schemaFor(DataRecord.class).withHeader();
    }
    public List<DataRecord> load() throws IOException {
        if (!Files.exists(pth)) {
            return new ArrayList<>();
        }
        try (var rows = map.readerFor(DataRecord.class).with(sch).<DataRecord>readValues(pth.toFile())) {
            return rows.readAll();
        }
    }
    public void save(List<DataRecord> records, boolean append) throws IOException {
        List<DataRecord> all = append ? load() : new ArrayList<>();
        all.addAll(records);
        map.writer(sch).writeValue(pth.toFile(), all);
    }
}
