package vsu.cs.dorofeyeva.hardwaretracker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.*;
import java.time.*;
import java.util.List;

import static vsu.cs.dorofeyeva.hardwaretracker.ListType.*;
import static org.junit.jupiter.api.Assertions.*;

class JsonStorageTest {
    private static final Clock CLOCK = Clock.systemDefaultZone();
    private static final LocalDate DATE = LocalDate.of(2026, 1, 1);

    @TempDir
    Path dir;

    private Path file() { return dir.resolve("hardwaretracker.json"); }

    @Test
    void loadsWhatWasSaved() throws IOException {
        Item a = new Item("SN-A", "Монитор Dell", Category.MONITOR, DATE);
        Item b = new Item("SN-B", "Samsung 970", Category.STORAGE, DATE);
        new JsonStorage(file()).save(new Inventory(CLOCK, List.of(a), List.of(b)));

        var loaded = new JsonStorage(file()).load(CLOCK);

        assertFalse(loaded.corrupted());
        assertEquals(List.of(a), loaded.inventory().items(WAREHOUSE));
        assertEquals(List.of(b), loaded.inventory().items(IN_USE));
    }

    @Test
    void missingFileGivesEmptyListsWithoutError() {
        var loaded = new JsonStorage(file()).load(CLOCK);

        assertFalse(loaded.corrupted());
        assertTrue(loaded.inventory().items(WAREHOUSE).isEmpty());
        assertTrue(loaded.inventory().items(IN_USE).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "not json",
            "{\"warehouse\": []}",
            // нет поля addedDate
            "{\"warehouse\":[{\"serialNumber\":\"SN-1\",\"model\":\"Model\",\"category\":\"CPU\"}],\"inUse\":[]}",
            // неизвестная категория
            "{\"warehouse\":[{\"serialNumber\":\"SN-1\",\"model\":\"Model\",\"category\":\"TV\",\"addedDate\":\"2026-01-01\"}],\"inUse\":[]}",
            // дубликат номера в разных списках
            "{\"warehouse\":[{\"serialNumber\":\"SN-1\",\"model\":\"Model\",\"category\":\"CPU\",\"addedDate\":\"2026-01-01\"}],"
                    + "\"inUse\":[{\"serialNumber\":\"sn-1\",\"model\":\"Model\",\"category\":\"CPU\",\"addedDate\":\"2026-01-01\"}]}"
    })
    void corruptedFileIsRenamedToBak(String content) throws IOException {
        Files.writeString(file(), content);

        var loaded = new JsonStorage(file()).load(CLOCK);

        assertTrue(loaded.corrupted());
        assertTrue(loaded.inventory().items(WAREHOUSE).isEmpty());
        assertEquals(content, Files.readString(dir.resolve("hardwaretracker.json.bak")));
        assertFalse(Files.exists(file()));
    }

    @Test
    void reportsSaveFailure() {
        JsonStorage storage = new JsonStorage(dir.resolve("missing/hardwaretracker.json"));

        assertThrows(IOException.class,
                () -> storage.save(new Inventory(CLOCK, List.of(), List.of())));
    }
}
