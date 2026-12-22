package coursach.storage;

import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import coursach.core.DataRecord;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class CsvStorage extends FileStorage {
    private final CsvMapper map;
    private final CsvSchema sch;
    public CsvStorage(Path pth, CsvMapper map) {
        super(pth);
        this.map = map;
        this.sch = map.schemaFor(DataRecord.class).withHeader();
    }

    @Override
    protected List<DataRecord> read(Path pth) throws IOException {
        try (var rows = map.readerFor(DataRecord.class).with(sch).<DataRecord>readValues(pth.toFile())) {
            return rows.readAll();
        }
    }

    @Override
    protected void write(Path pth, List<DataRecord> rows) throws IOException {
        map.writer(sch).writeValue(pth.toFile(), rows);
    }
}
