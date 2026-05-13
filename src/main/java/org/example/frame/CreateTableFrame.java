package org.example.frame;


import org.example.service.DataService;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class CreateTableFrame extends JFrame implements ActionListener {

    private final JTextField tableNameField;
    private final DefaultTableModel columnsTableModel;
    private final JComboBox<String> columnTypeComboBox;
    private final JTextField columnNameField;
    private final JCheckBox notNullCheckBox;
    private final JCheckBox primaryKeyCheckBox;
    private final JTextField foreignKeyRefTableField;
    private final JTextField foreignKeyRefColumnField;

    private final DataService dataService;

    public CreateTableFrame(String title, DataService dataService) {
        super(title);
        this.dataService = dataService;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(800, 600);
        setLayout(new BorderLayout());

        // --- Панель ввода имени таблицы ---
        JPanel tableNamePanel = new JPanel(new FlowLayout());
        tableNameField = new JTextField(20);
        tableNamePanel.add(new JLabel("Table Name:"));
        tableNamePanel.add(tableNameField);
        add(tableNamePanel, BorderLayout.NORTH);

        // --- Панель для добавления столбцов ---
        JPanel columnEntryPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 1: Column Name
        gbc.gridx = 0; gbc.gridy = 0; columnEntryPanel.add(new JLabel("Column Name:"), gbc);
        columnNameField = new JTextField(15);
        gbc.gridx = 1; gbc.gridy = 0; columnEntryPanel.add(columnNameField, gbc);

        // Row 2: Column Type
        gbc.gridx = 0; gbc.gridy = 1; columnEntryPanel.add(new JLabel("Column Type:"), gbc);
        String[] columnTypes = {"INTEGER", "TEXT", "REAL", "DATE", "BLOB"}; // SQLite types
        columnTypeComboBox = new JComboBox<>(columnTypes);
        gbc.gridx = 1; gbc.gridy = 1; columnEntryPanel.add(columnTypeComboBox, gbc);

        // Row 3: Constraints
        gbc.gridx = 0; gbc.gridy = 2; columnEntryPanel.add(new JLabel("Constraints:"), gbc);
        notNullCheckBox = new JCheckBox("NOT NULL");
        primaryKeyCheckBox = new JCheckBox("PRIMARY KEY");
        gbc.gridx = 1; gbc.gridy = 2;
        JPanel constraintsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        constraintsPanel.add(notNullCheckBox);
        constraintsPanel.add(primaryKeyCheckBox);
        columnEntryPanel.add(constraintsPanel, gbc);

        // Row 4: Foreign Key
        gbc.gridx = 0; gbc.gridy = 3; columnEntryPanel.add(new JLabel("Foreign Key (Table.Column):"), gbc);
        foreignKeyRefTableField = new JTextField(10);
        foreignKeyRefColumnField = new JTextField(10);
        gbc.gridx = 1; gbc.gridy = 3;
        JPanel fkPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        fkPanel.add(foreignKeyRefTableField);
        fkPanel.add(new JLabel("."));
        fkPanel.add(foreignKeyRefColumnField);
        columnEntryPanel.add(fkPanel, gbc);


        JButton addColumnButton = new JButton("Add Column");
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2; columnEntryPanel.add(addColumnButton, gbc);

        addColumnButton.addActionListener(this);

        // --- Таблица для отображения добавленных столбцов ---
        String[] columnNames = {"Name", "Type", "NOT NULL", "PRIMARY KEY", "Foreign Key"};
        columnsTableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Столбцы в таблице только для чтения
            }
        };
        JTable columnsTable = new JTable(columnsTableModel);
        JScrollPane tableScrollPane = new JScrollPane(columnsTable);
        tableScrollPane.setPreferredSize(new Dimension(750, 200));

        // --- Кнопки действия ---
        JButton createTableButton = new JButton("Create Table");
        createTableButton.addActionListener(this);
        JButton dropTableButton = new JButton("Drop Table");
        dropTableButton.addActionListener(this);
        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(this);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        buttonPanel.add(createTableButton);
        buttonPanel.add(dropTableButton);
        buttonPanel.add(cancelButton);

        // --- Компоновка окна ---
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.add(columnEntryPanel, BorderLayout.NORTH);
        centerPanel.add(tableScrollPane, BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        setVisible(false);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        String command = e.getActionCommand();

        if ("Add Column".equals(command)) {
            addColumnToTable();
        } else if ("Create Table".equals(command)) {
            createTable();
        } else if ("Drop Table".equals(command)) {
            dropTable();
        } else if ("Cancel".equals(command)) {
            dispose(); // Закрыть окно
        }
    }

    private void addColumnToTable() {
        String columnName = columnNameField.getText().trim();
        String columnType = (String) columnTypeComboBox.getSelectedItem();
        boolean isNotNull = notNullCheckBox.isSelected();
        boolean isPrimaryKey = primaryKeyCheckBox.isSelected();
        String fkTable = foreignKeyRefTableField.getText().trim();
        String fkColumn = foreignKeyRefColumnField.getText().trim();

        if (columnName.isEmpty() || columnType == null) {
            JOptionPane.showMessageDialog(this, "Please enter column name and select a type.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Проверяем, не является ли столбец первичным ключом И внешним ключом одновременно (обычно некорректно, но SQLite позволяет)
        // Более строгая проверка может быть добавлена здесь.

        String fkString = "";
        if (!fkTable.isEmpty() && !fkColumn.isEmpty()) {
            fkString = fkTable + "." + fkColumn;
        } else if (!fkTable.isEmpty() || !fkColumn.isEmpty()) {
            // Если заполнено одно, но не другое - это ошибка
            JOptionPane.showMessageDialog(this, "For Foreign Key, both table and column must be specified.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        columnsTableModel.addRow(new Object[]{columnName, columnType, isNotNull, isPrimaryKey, fkString});

        // Очищаем поля для следующего столбца
        columnNameField.setText("");
        columnTypeComboBox.setSelectedIndex(0);
        notNullCheckBox.setSelected(false);
        primaryKeyCheckBox.setSelected(false);
        foreignKeyRefTableField.setText("");
        foreignKeyRefColumnField.setText("");
    }

    private void createTable() {
        String tableName = tableNameField.getText().trim();
        if (tableName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a table name.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (columnsTableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Please add at least one column to the table.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Формируем SQL CREATE TABLE запрос
        StringBuilder sqlBuilder = new StringBuilder("CREATE TABLE ");
        sqlBuilder.append(tableName).append(" (");

        boolean hasPrimaryKey = false;

        for (int i = 0; i < columnsTableModel.getRowCount(); i++) {
            String columnName = (String) columnsTableModel.getValueAt(i, 0);
            String columnType = (String) columnsTableModel.getValueAt(i, 1);
            boolean isNotNull = (Boolean) columnsTableModel.getValueAt(i, 2);
            boolean isPrimaryKey = (Boolean) columnsTableModel.getValueAt(i, 3);
            String fkInfo = (String) columnsTableModel.getValueAt(i, 4);

            sqlBuilder.append(columnName).append(" ").append(columnType);

            if (isNotNull) {
                sqlBuilder.append(" NOT NULL");
            }
            if (isPrimaryKey) {
                sqlBuilder.append(" PRIMARY KEY");
                hasPrimaryKey = true;
            }

            if (!fkInfo.isEmpty()) {
                String[] fkParts = fkInfo.split("\\.");
                if (fkParts.length == 2) {
                    sqlBuilder.append(" REFERENCES \"").append(fkParts[0]).append("\" (\"").append(fkParts[1]).append("\")");
                } else {
                    // Ошибка в формате FK
                    JOptionPane.showMessageDialog(this, "Invalid Foreign Key format for column " + columnName + ". Expected Table.Column.", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }

            if (i < columnsTableModel.getRowCount() - 1) {
                sqlBuilder.append(", ");
            }
        }

        sqlBuilder.append(");");

        String createTableSQL = sqlBuilder.toString();
        System.out.println("Generated SQL: " + createTableSQL); // Отладка

        try {
            // Выполняем SQL-запрос через DataService
            dataService.createTable(createTableSQL);
            JOptionPane.showMessageDialog(this, "Table '" + tableName + "' created successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            dispose(); // Закрыть окно после успешного создания
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error creating table: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void dropTable() {
        String tableName = tableNameField.getText().trim();
        if (tableName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a table name.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        boolean mapped = dataService.hasEntityForTable(tableName);
        int confirm = JOptionPane.showConfirmDialog(
                this,
                (mapped ? "Table is mapped by an Entity. Dropping may break the app. " : "") +
                        "Are you sure you want to drop table '" + tableName + "'?",
                "Confirm Drop",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            dataService.dropTable(tableName, true);
            JOptionPane.showMessageDialog(this, "Table '" + tableName + "' dropped successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error dropping table: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void setVisible(boolean visible) {
        super.setVisible(visible);
    }
}
