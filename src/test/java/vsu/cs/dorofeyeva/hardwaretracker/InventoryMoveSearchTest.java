package vsu.cs.dorofeyeva.hardwaretracker;

import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.List;

import static vsu.cs.dorofeyeva.hardwaretracker.ListType.*;
import static org.junit.jupiter.api.Assertions.*;

class InventoryMoveSearchTest {
    private static final LocalDate DATE = LocalDate.of(2026, 1, 1);
    private static final Item A = new Item("SN-A", "Kingston Fury", Category.RAM, DATE);
    private static final Item B = new Item("SN-B", "Core i5", Category.CPU, DATE);
    private static final Item C = new Item("XY-C", "Kingston A400", Category.STORAGE, DATE);

    private final Inventory inventory =
            new Inventory(Clock.systemDefaultZone(), List.of(A, B, C), List.of());

    @Test
    void movesToEndKeepingSourceOrder() {
        inventory.move(WAREHOUSE, List.of("SN-B"));
        inventory.move(WAREHOUSE, List.of("XY-C", "SN-A"));

        assertEquals(List.of(B, A, C), inventory.items(IN_USE));
        assertTrue(inventory.items(WAREHOUSE).isEmpty());
    }

    @Test
    void returnsToWarehouseWithoutChangingDate() {
        inventory.move(WAREHOUSE, List.of("SN-A"));
        inventory.move(IN_USE, List.of("SN-A"));

        assertEquals(List.of(B, C, A), inventory.items(WAREHOUSE));
        assertTrue(inventory.items(IN_USE).isEmpty());
    }

    @Test
    void searchesBySerialAndModelIgnoringCase() {
        assertEquals(List.of(A, B), inventory.search(WAREHOUSE, "sn-"));
        assertEquals(List.of(A, C), inventory.search(WAREHOUSE, "KINGSTON"));
        assertEquals(List.of(A, B, C), inventory.search(WAREHOUSE, ""));
        assertTrue(inventory.search(WAREHOUSE, "nothing").isEmpty());
        assertTrue(inventory.search(IN_USE, "sn").isEmpty());
    }
}
