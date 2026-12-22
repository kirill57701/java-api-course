package coursach.storage;

import coursach.core.DataRecord;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

abstract class FileStorage implements Storage {
    private final Path file;

    FileStorage(Path file) {
        this.file = file.toAbsolutePath();
    }

    protected abstract List<DataRecord> read(Path path) throws IOException;
    protected abstract void write(Path path, List<DataRecord> rows) throws IOException;

    @Override
    public synchronized List<DataRecord> load() throws IOException {
        if (Files.notExists(file) || Files.size(file) == 0) return new ArrayList<>();
        return read(file);
    }

    @Override
    public synchronized void save(List<DataRecord> rows, boolean append) throws IOException {
        List<DataRecord> all = append ? load() : new ArrayList<>();
        all.addAll(rows);
        Files.createDirectories(file.getParent());
        Path tmp = Files.createTempFile(file.getParent(), "results-", ".tmp");
        try {
            write(tmp, all);
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
