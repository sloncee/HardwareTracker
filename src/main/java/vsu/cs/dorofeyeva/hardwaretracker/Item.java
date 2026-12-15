package vsu.cs.dorofeyeva.hardwaretracker;

import java.time.LocalDate;

public record Item(String serialNumber, String model, Category category, LocalDate addedDate) {
}
