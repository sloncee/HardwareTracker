package vsu.cs.dorofeyeva.hardwaretracker;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.*;

public class MainWindow extends JFrame {
    private final JsonStorage storage;
    private final Inventory inventory;
    private final ListPanel warehouse;
    private final ListPanel inUse;

    private MainWindow(JsonStorage storage, Inventory inventory) {
        super("HardwareTracker");
        this.storage = storage;
        this.inventory = inventory;
        warehouse = new ListPanel("Склад", ListType.WAREHOUSE, inventory);
        inUse = new ListPanel("В работе", ListType.IN_USE, inventory);

        ItemForm form = new ItemForm();
        JButton accept = new JButton("Принять на склад");
        accept.addActionListener(e -> {
            var errors = inventory.add(form.serial.getText(), form.model.getText(),
                    (Category) form.category.getSelectedItem());
            if (errors.isEmpty()) {
                form.serial.setText("");
                form.model.setText("");
                form.category.setSelectedItem(Category.CPU);
                changed();
            }
            form.showErrors(errors);
        });
        JPanel top = new JPanel();
        top.add(form);
        top.add(accept);

        JPanel moves = new JPanel(new GridBagLayout());
        JPanel column = new JPanel(new GridLayout(2, 1, 0, 8));
        column.add(moveButton("Выдать >", warehouse));
        column.add(moveButton("< Вернуть на склад", inUse));
        moves.add(column);

        for (ListPanel panel : new ListPanel[]{warehouse, inUse}) {
            panel.edit.addActionListener(e -> edit(panel));
            panel.delete.addActionListener(e -> delete(panel));
            panel.setPreferredSize(new Dimension(540, 450));
        }
        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.X_AXIS));
        center.add(warehouse);
        center.add(moves);
        center.add(inUse);
        moves.setMaximumSize(new Dimension(180, Integer.MAX_VALUE));

        add(top, BorderLayout.NORTH);
        add(center);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setLocationRelativeTo(null);
    }

    private JButton moveButton(String title, ListPanel from) {
        JButton button = new JButton(title);
        button.setEnabled(false);
        from.table.getSelectionModel().addListSelectionListener(
                e -> button.setEnabled(from.table.getSelectedRowCount() > 0));
        button.addActionListener(e -> {
            inventory.move(from.type, from.selected());
            changed();
        });
        return button;
    }

    private void delete(ListPanel panel) {
        Set<String> selected = panel.selected();
        Object[] options = {"Да", "Нет"};
        int answer = JOptionPane.showOptionDialog(this,
                "Вы действительно хотите списать выбранные позиции (" + selected.size()
                        + " шт.)? Действие необратимо", "Списание", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE, null, options, options[1]);
        if (answer == 0) {
            inventory.delete(panel.type, selected);
            changed();
        }
    }

    private void edit(ListPanel panel) {
        Item item = panel.selectedItem();
        ItemForm form = new ItemForm();
        form.serial.setText(item.serialNumber());
        form.model.setText(item.model());
        form.category.setSelectedItem(item.category());

        JDialog dialog = new JDialog(this, "Редактирование", true);
        JButton save = new JButton("Сохранить");
        JButton cancel = new JButton("Отмена");
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            var errors = inventory.update(item.serialNumber(), form.serial.getText(),
                    form.model.getText(), (Category) form.category.getSelectedItem());
            form.showErrors(errors);
            if (errors.isEmpty()) {
                dialog.dispose();
                panel.refresh(Set.of(form.serial.getText().strip()));
                changed();
            }
        });
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        JPanel buttons = new JPanel();
        buttons.add(save);
        buttons.add(cancel);
        dialog.add(form);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void changed() {
        warehouse.refresh();
        inUse.refresh();
        save();
    }

    private void save() {
        try {
            storage.save(inventory);
        } catch (IOException e) {
            error("Не удалось сохранить данные. Изменения будут потеряны при закрытии приложения");
        }
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JsonStorage storage = new JsonStorage(Path.of("hardwaretracker.json"));
            var loaded = storage.load(Clock.systemDefaultZone());
            MainWindow window = new MainWindow(storage, loaded.inventory());
            window.setVisible(true);
            if (loaded.corrupted()) {
                window.error("Не удалось прочитать файл данных. Он сохранён как "
                        + "hardwaretracker.json.bak, создан новый пустой список");
            }
            window.save(); // при первом запуске создаёт файл
        });
    }
}