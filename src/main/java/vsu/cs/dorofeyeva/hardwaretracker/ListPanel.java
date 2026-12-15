package vsu.cs.dorofeyeva.hardwaretracker;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.stream.*;

class ListPanel extends JPanel {
    final ListType type;
    private final Inventory inventory;
    private final JTextField query = new JTextField();
    private final JLabel count = new JLabel();
    final JButton edit = new JButton("Изменить");
    final JButton delete = new JButton("Списать выбранное");

    private final DefaultTableModel rows = new DefaultTableModel(
            new String[]{"Серийный номер", "Модель", "Категория", "Дата добавления"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private List<Item> visible = List.of();

    final JTable table = new JTable(rows) {
        @Override
        protected void processMouseEvent(MouseEvent e) {
            if (!onEmptyArea(e)) super.processMouseEvent(e);
            else if (e.getID() == MouseEvent.MOUSE_PRESSED) {
                requestFocusInWindow();
                clearSelection();
            }
        }

        @Override
        protected void processMouseMotionEvent(MouseEvent e) {
            if (!onEmptyArea(e)) super.processMouseMotionEvent(e);
        }

        private boolean onEmptyArea(MouseEvent e) {
            return rowAtPoint(e.getPoint()) < 0;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getRowCount() == 0 && !query.getText().isEmpty()) {
                g.drawString("Ничего не найдено", 10, 20);
            }
        }
    };

    ListPanel(String title, ListType type, Inventory inventory) {
        super(new BorderLayout(0, 4));
        this.type = type;
        this.inventory = inventory;
        setBorder(BorderFactory.createTitledBorder(title));
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        int[] widths = {120, 190, 110, 100};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.registerKeyboardAction(e -> table.clearSelection(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), WHEN_FOCUSED);
        table.getSelectionModel().addListSelectionListener(e -> updateState());
        query.getDocument().addDocumentListener((Changes) this::refresh);

        JPanel search = new JPanel(new BorderLayout(4, 0));
        search.add(new JLabel("Поиск:"), BorderLayout.WEST);
        search.add(query);
        JPanel buttons = new JPanel();
        buttons.add(edit);
        buttons.add(delete);
        JPanel bottom = new JPanel(new GridLayout(2, 1));
        bottom.add(count);
        bottom.add(buttons);
        add(search, BorderLayout.NORTH);
        add(new JScrollPane(table));
        add(bottom, BorderLayout.SOUTH);
        refresh();
    }

    Set<String> selected() {
        return Arrays.stream(table.getSelectedRows())
                .mapToObj(i -> visible.get(i).serialNumber()).collect(Collectors.toSet());
    }

    Item selectedItem() {
        return visible.get(table.getSelectedRow());
    }

    void refresh() {
        refresh(selected());
    }

    /** Выделение сохраняется только у видимых записей. */
    void refresh(Set<String> keep) {
        visible = inventory.search(type, query.getText());
        rows.setRowCount(0);
        for (Item item : visible) {
            rows.addRow(new Object[]{item.serialNumber(), item.model(),
                    item.category(), item.addedDate()});
        }
        for (int i = 0; i < visible.size(); i++) {
            if (keep.contains(visible.get(i).serialNumber())) {
                table.addRowSelectionInterval(i, i);
            }
        }
        updateState();
        table.repaint();
    }

    private void updateState() {
        int n = table.getSelectedRowCount();
        count.setText("Всего единиц: " + inventory.items(type).size() + " (выбрано: " + n + ")");
        edit.setEnabled(n == 1);
        delete.setEnabled(n > 0);
    }
}