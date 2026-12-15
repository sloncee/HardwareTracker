package vsu.cs.dorofeyeva.hardwaretracker;

import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.List;

import static vsu.cs.dorofeyeva.hardwaretracker.ListType.*;
import static org.junit.jupiter.api.Assertions.*;

class InventoryEditTest {
    private static final LocalDate DATE = LocalDate.of(2026, 1, 1);
    private static final Item A = new Item("SN-A", "Model A", Category.CPU, DATE);
    private static final Item B = new Item("SN-B", "Model B", Category.RAM, DATE);
    private static final Item C = new Item("SN-C", "Model C", Category.GPU, DATE);

    private final Inventory inventory =
            new Inventory(Clock.systemDefaultZone(), List.of(A), List.of(B, C));

    @Test
    void updatesItemInPlaceKeepingDateAndList() {
        assertTrue(inventory.update("SN-B", " NEW-1 ", " New model ", Category.OTHER).isEmpty());

        Item updated = new Item("NEW-1", "New model", Category.OTHER, DATE);
        assertEquals(List.of(updated, C), inventory.items(IN_USE));
        assertEquals(List.of(A), inventory.items(WAREHOUSE));
    }

    @Test
    void ownSerialNumberIsNotDuplicate() {
        assertTrue(inventory.update("SN-A", "sn-a", "Model A", Category.CPU).isEmpty());
        assertEquals("sn-a", inventory.items(WAREHOUSE).get(0).serialNumber());
    }

    @Test
    void rejectsSerialNumberOfAnotherItem() {
        assertTrue(inventory.update("SN-A", "sn-b", "Model A", Category.CPU)
                .containsKey(Field.SERIAL_NUMBER));
        assertEquals(List.of(A), inventory.items(WAREHOUSE));
    }

    @Test
    void invalidDataLeavesItemUnchanged() {
        assertEquals(2, inventory.update("SN-A", "-", " ", Category.RAM).size());
        assertEquals(List.of(A), inventory.items(WAREHOUSE));
    }
}
