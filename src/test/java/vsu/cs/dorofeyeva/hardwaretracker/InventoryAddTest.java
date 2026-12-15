package vsu.cs.dorofeyeva.hardwaretracker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.*;
import java.util.List;
import java.util.Map;

import static vsu.cs.dorofeyeva.hardwaretracker.Field.*;
import static vsu.cs.dorofeyeva.hardwaretracker.ListType.*;
import static org.junit.jupiter.api.Assertions.*;

class InventoryAddTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-08T12:00:00Z"), ZoneOffset.UTC);
    private static final Item OLD =
            new Item("AB-1", "Old CPU", Category.CPU, LocalDate.of(2026, 1, 1));

    private final Inventory inventory = new Inventory(CLOCK, List.of(), List.of());

    @Test
    void addsTrimmedItemToEndOfWarehouse() {
        Inventory filled = new Inventory(CLOCK, List.of(OLD), List.of());

        assertTrue(filled.add("  SN-0042 ", " Kingston Fury ", Category.RAM).isEmpty());

        Item added = new Item("SN-0042", "Kingston Fury", Category.RAM, TODAY);
        assertEquals(List.of(OLD, added), filled.items(WAREHOUSE));
        assertTrue(filled.items(IN_USE).isEmpty());
    }

    @Test
    void reportsBothEmptyFieldsAtOnce() {
        Map<Field, String> errors = inventory.add("   ", "", Category.CPU);

        assertEquals(Map.of(
                SERIAL_NUMBER, "Заполните поле «Серийный номер»",
                MODEL, "Заполните поле «Модель»"), errors);
        assertTrue(inventory.items(WAREHOUSE).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"2,false", "3,true", "30,true", "31,false"})
    void checksSerialNumberLength(int length, boolean valid) {
        Map<Field, String> errors = inventory.add("a".repeat(length), "Model", Category.CPU);

        assertEquals(valid ? null : "Серийный номер должен содержать от 3 до 30 символов",
                errors.get(SERIAL_NUMBER));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-AB1", "AB1-", "AB_1", "AB 1", "АБВ1"})
    void rejectsBadSerialNumberFormat(String serial) {
        assertEquals("Серийный номер может содержать только латинские буквы, цифры и дефис; "
                        + "дефис не может стоять в начале и в конце",
                inventory.add(serial, "Model", Category.CPU).get(SERIAL_NUMBER));
        assertTrue(inventory.items(WAREHOUSE).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"1,false", "2,true", "50,true", "51,false"})
    void checksModelLength(int length, boolean valid) {
        Map<Field, String> errors = inventory.add("SN-1", "m".repeat(length), Category.CPU);

        assertEquals(valid ? null : "Модель должна содержать от 2 до 50 символов",
                errors.get(MODEL));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rejectsDuplicateIgnoringCaseInBothLists(boolean inWarehouse) {
        Inventory filled = new Inventory(CLOCK,
                inWarehouse ? List.of(OLD) : List.of(),
                inWarehouse ? List.of() : List.of(OLD));

        assertEquals("Комплектующее с таким серийным номером уже зарегистрировано",
                filled.add("ab-1", "Model", Category.CPU).get(SERIAL_NUMBER));
        assertEquals(1, filled.items(WAREHOUSE).size() + filled.items(IN_USE).size());
    }
}
