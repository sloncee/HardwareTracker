package vsu.cs.dorofeyeva.hardwaretracker;

public enum Category {
    CPU("CPU"),
    RAM("RAM"),
    GPU("GPU"),
    STORAGE("Storage (SSD/HDD)"),
    POWER_SUPPLY("Power Supply"),
    MONITOR("Monitor"),
    OTHER("Other");

    private final String title;

    Category(String title) {
        this.title = title;
    }

    @Override
    public String toString() {
        return title;
    }
}
