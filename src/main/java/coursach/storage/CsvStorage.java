package coursach.storage;

import coursach.core.DataRecord;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CsvStorage implements Storage {
    private final Path pth;
    private final CsvMapper map;
    private final CsvSchema sch = CsvSchema.builder().addColumn("source").addColumn("query").addColumn("title").addColumn("value").addColumn("collectedAt").setUseHeader(true).build();
    public CsvStorage(Path pth, CsvMapper map) {
        this.pth = pth;
        this.map = map;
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
