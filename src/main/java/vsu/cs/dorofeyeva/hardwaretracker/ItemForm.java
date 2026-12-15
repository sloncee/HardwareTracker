package vsu.cs.dorofeyeva.hardwaretracker;

import javax.swing.*;
import javax.swing.event.*;
import java.awt.*;
import java.util.Map;

/** Три поля с сообщениями об ошибках: для добавления и редактирования. */
class ItemForm extends JPanel {
    final JTextField serial = new JTextField(18);
    final JTextField model = new JTextField(18);
    final JComboBox<Category> category = new JComboBox<>(Category.values());
    private final JLabel serialError = new JLabel(" ");
    private final JLabel modelError = new JLabel(" ");

    ItemForm() {
        super(new GridLayout(1, 3, 8, 0));
        add(column("Серийный номер", serial, serialError));
        add(column("Модель", model, modelError));
        add(column("Категория", category, new JLabel(" ")));
    }

    private JPanel column(String title, JComponent input, JLabel error) {
        JPanel top = new JPanel(new GridLayout(2, 1));
        top.add(new JLabel(title));
        top.add(input);
        error.setForeground(Color.RED);
        error.setVerticalAlignment(SwingConstants.TOP);
        error.setPreferredSize(new Dimension(220, 55));
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(top, BorderLayout.NORTH);
        panel.add(error);
        if (input instanceof JTextField field) {
            var border = field.getBorder();
            field.getDocument().addDocumentListener((Changes) () -> {
                field.setBorder(border);
                error.setText(" ");
            });
            error.addPropertyChangeListener("text", e -> {
                if (!error.getText().isBlank()) {
                    field.setBorder(BorderFactory.createLineBorder(Color.RED));
                }
            });
        }
        return panel;
    }

    void showErrors(Map<Field, String> errors) {
        show(serialError, errors.get(Field.SERIAL_NUMBER));
        show(modelError, errors.get(Field.MODEL));
    }

    private void show(JLabel label, String message) {
        label.setText(message == null ? " " : "<html>" + message + "</html>");
    }
}

interface Changes extends DocumentListener {
    void changed();
    default void insertUpdate(DocumentEvent e) { changed(); }
    default void removeUpdate(DocumentEvent e) { changed(); }
    default void changedUpdate(DocumentEvent e) { changed(); }
}
