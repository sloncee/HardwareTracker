package vsu.cs.dorofeyeva.hardwaretracker;

import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.List;

import static vsu.cs.dorofeyeva.hardwaretracker.ListType.*;
import static org.junit.jupiter.api.Assertions.*;

class InventoryDeleteTest {
    private static final LocalDate DATE = LocalDate.of(2026, 1, 1);
    private static final Item A = new Item("SN-A", "Model A", Category.CPU, DATE);
    private static final Item B = new Item("SN-B", "Model B", Category.RAM, DATE);
    private static final Item C = new Item("SN-C", "Model C", Category.GPU, DATE);

    @Test
    void deletesOnlySelectedItemsKeepingOrder() {
        Inventory inventory = new Inventory(Clock.systemDefaultZone(), List.of(A, B, C), List.of());

        inventory.delete(WAREHOUSE, List.of("SN-A", "SN-C"));

        assertEquals(List.of(B), inventory.items(WAREHOUSE));
    }

    @Test
    void deletedSerialNumberCanBeUsedAgain() {
        Inventory inventory = new Inventory(Clock.systemDefaultZone(), List.of(A), List.of(B));

        inventory.delete(IN_USE, List.of("SN-B"));

        assertTrue(inventory.items(IN_USE).isEmpty());
        assertEquals(List.of(A), inventory.items(WAREHOUSE));
        assertTrue(inventory.add("SN-B", "Model B", Category.RAM).isEmpty());
    }
}
