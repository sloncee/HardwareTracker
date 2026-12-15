package vsu.cs.dorofeyeva.hardwaretracker;

import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

public class Inventory {
    private static final Pattern SERIAL = Pattern.compile("[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?");

    private final Clock clock;
    private final Map<ListType, List<Item>> lists = new EnumMap<>(ListType.class);

    public Inventory(Clock clock, List<Item> warehouse, List<Item> inUse) {
        this.clock = clock;
        lists.put(ListType.WAREHOUSE, new ArrayList<>(warehouse));
        lists.put(ListType.IN_USE, new ArrayList<>(inUse));
    }

    public List<Item> items(ListType type) {
        return List.copyOf(lists.get(type));
    }

    /** Возвращает ошибки по полям; пустой результат означает успех. */
    public Map<Field, String> add(String serialNumber, String model, Category category) {
        String serial = serialNumber.strip();
        String name = model.strip();
        Map<Field, String> errors = validate(serial, name, null);
        if (errors.isEmpty()) {
            lists.get(ListType.WAREHOUSE)
                    .add(new Item(serial, name, category, LocalDate.now(clock)));
        }
        return errors;
    }

    public Map<Field, String> update(String currentSerial, String serialNumber,
                                     String model, Category category) {
        String serial = serialNumber.strip();
        String name = model.strip();
        Map<Field, String> errors = validate(serial, name, currentSerial);
        if (errors.isEmpty()) {
            for (List<Item> list : lists.values()) {
                list.replaceAll(item -> item.serialNumber().equals(currentSerial)
                        ? new Item(serial, name, category, item.addedDate())
                        : item);
            }
        }
        return errors;
    }

    public void delete(ListType type, Collection<String> serialNumbers) {
        lists.get(type).removeIf(item -> serialNumbers.contains(item.serialNumber()));
    }

    /** Переносит записи в конец другого списка, сохраняя их порядок. */
    public void move(ListType from, Collection<String> serialNumbers) {
        ListType to = from == ListType.WAREHOUSE ? ListType.IN_USE : ListType.WAREHOUSE;
        List<Item> moved = lists.get(from).stream()
                .filter(item -> serialNumbers.contains(item.serialNumber()))
                .toList();
        lists.get(from).removeAll(moved);
        lists.get(to).addAll(moved);
    }

    public List<Item> search(ListType type, String query) {
        String q = query.toLowerCase(Locale.ROOT);
        return lists.get(type).stream()
                .filter(item -> item.serialNumber().toLowerCase(Locale.ROOT).contains(q)
                        || item.model().toLowerCase(Locale.ROOT).contains(q))
                .toList();
    }

    private Map<Field, String> validate(String serial, String model, String ownSerial) {
        Map<Field, String> errors = new EnumMap<>(Field.class);

        if (serial.isEmpty()) {
            errors.put(Field.SERIAL_NUMBER, "Заполните поле «Серийный номер»");
        } else if (serial.length() < 3 || serial.length() > 30) {
            errors.put(Field.SERIAL_NUMBER, "Серийный номер должен содержать от 3 до 30 символов");
        } else if (!SERIAL.matcher(serial).matches()) {
            errors.put(Field.SERIAL_NUMBER, "Серийный номер может содержать только латинские буквы, "
                    + "цифры и дефис; дефис не может стоять в начале и в конце");
        } else if (exists(serial, ownSerial)) {
            errors.put(Field.SERIAL_NUMBER, "Комплектующее с таким серийным номером уже зарегистрировано");
        }

        if (model.isEmpty()) {
            errors.put(Field.MODEL, "Заполните поле «Модель»");
        } else if (model.length() < 2 || model.length() > 50) {
            errors.put(Field.MODEL, "Модель должна содержать от 2 до 50 символов");
        }
        return errors;
    }

    private boolean exists(String serial, String ownSerial) {
        return lists.values().stream()
                .flatMap(List::stream)
                .map(Item::serialNumber)
                .filter(other -> !other.equals(ownSerial))
                .anyMatch(serial::equalsIgnoreCase);
    }
}
