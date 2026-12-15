package vsu.cs.dorofeyeva.hardwaretracker;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;

import java.io.IOException;
import java.nio.file.*;
import java.time.*;
import java.util.*;

public class JsonStorage {
    private final Path file;
    private final ObjectMapper mapper =
            new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private boolean blocked; // повреждённый файл не удалось сохранить в .bak

    public JsonStorage(Path file) { this.file = file; }

    /** corrupted = true, если файл был повреждён и заменён пустым списком. */
    public record Loaded(Inventory inventory, boolean corrupted) {}

    public Loaded load(Clock clock) {
        Inventory empty = new Inventory(clock, List.of(), List.of());
        if (Files.notExists(file)) return new Loaded(empty, false);
        try {
            JsonNode root = mapper.readTree(Files.readAllBytes(file));
            Inventory check = new Inventory(clock, List.of(), List.of());
            List<Item> warehouse = read(root.get("warehouse"), check);
            List<Item> inUse = read(root.get("inUse"), check);
            return new Loaded(new Inventory(clock, warehouse, inUse), false);
        } catch (IOException | RuntimeException e) {
            try {
                Files.move(file, file.resolveSibling(file.getFileName() + ".bak"),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException moveError) {
                blocked = true;
            }
            return new Loaded(empty, true);
        }
    }

    /** check накапливает прочитанные записи, чтобы проверить ограничения и дубликаты. */
    private List<Item> read(JsonNode array, Inventory check) {
        if (array == null || !array.isArray()) throw new IllegalArgumentException("array");
        List<Item> items = new ArrayList<>();
        for (JsonNode node : array) {
            String serial = text(node, "serialNumber");
            String model = text(node, "model");
            String title = text(node, "category");
            Category category = Arrays.stream(Category.values())
                    .filter(c -> c.toString().equals(title)).findFirst().orElseThrow();
            LocalDate date = LocalDate.parse(text(node, "addedDate"));
            if (!serial.equals(serial.strip()) || !model.equals(model.strip())
                    || !check.add(serial, model, category).isEmpty()) {
                throw new IllegalArgumentException("item");
            }
            items.add(new Item(serial, model, category, date));
        }
        return items;
    }

    private String text(JsonNode node, String name) {
        JsonNode value = node.get(name);
        if (value == null || !value.isTextual()) throw new IllegalArgumentException(name);
        return value.asText();
    }

    public void save(Inventory inventory) throws IOException {
        if (blocked || Files.exists(file) && !Files.isWritable(file)) {
            throw new IOException("Файл недоступен для записи");
        }
        ObjectNode root = mapper.createObjectNode();
        write(root.putArray("warehouse"), inventory.items(ListType.WAREHOUSE));
        write(root.putArray("inUse"), inventory.items(ListType.IN_USE));
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(temp, mapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(root));
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    private void write(ArrayNode array, List<Item> items) {
        for (Item item : items) {
            array.addObject()
                    .put("serialNumber", item.serialNumber())
                    .put("model", item.model())
                    .put("category", item.category().toString())
                    .put("addedDate", item.addedDate().toString());
        }
    }
}
