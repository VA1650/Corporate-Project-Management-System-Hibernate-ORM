package org.example.frame;

import org.example.service.DataService;
import org.example.user.User;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;

public class DeleteFrame extends JFrame implements ActionListener {

    private final JComboBox<String> tableComboBox;
    private final JComboBox<String> rowComboBox;
    private final JButton deleteButton;
    private final DataService dataService; // Заменили DatabaseConnector на DataService
    private final User user;

    public DeleteFrame(String title, DataService dataService, User user) { // Принимаем DataService в конструкторе
        super(title);
        this.dataService = dataService;
        this.user = user;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(600, 400);
        setLayout(new BorderLayout());

        tableComboBox = new JComboBox<>();
        tableComboBox.addItem("");
        rowComboBox = new JComboBox<>();
        deleteButton = new JButton("Delete Row");

        List<String> tableNames = dataService.getTableNames(); // Получаем имена сущностей
        for (String tableName : tableNames) {
            tableComboBox.addItem(tableName);
        }

        tableComboBox.addActionListener(e -> populateRowComboBox((String) tableComboBox.getSelectedItem()));
        deleteButton.addActionListener(this);

        JPanel inputPanel = new JPanel(new GridLayout(2, 2));
        inputPanel.add(new JLabel("Table:"));
        inputPanel.add(tableComboBox);
        inputPanel.add(new JLabel("Row to Delete:"));
        inputPanel.add(rowComboBox);

        add(inputPanel, BorderLayout.NORTH);
        add(deleteButton, BorderLayout.SOUTH);

        setVisible(false);
    }

    private String toEntityClassSimpleName(String tableName) {
        if (tableName == null || tableName.isEmpty()) return tableName;
        return switch (tableName) {
            case "employees" -> "Employees";
            case "departments" -> "Departments";
            case "projects" -> "Projects";
            case "employee_projects" -> "Employee_projects";
            case "project_tasks" -> "Project_tasks";
            default -> Character.toUpperCase(tableName.charAt(0)) + tableName.substring(1);
        };
    }

    private void populateRowComboBox(String tableName) {
        rowComboBox.removeAllItems();
        if (tableName != null && !tableName.isEmpty()) {
            List<String> rowIdentifiers;
            if (dataService.hasEntityForTable(tableName)) {
                rowIdentifiers = dataService.getRowIdentifiers(tableName);
            } else {
                rowIdentifiers = dataService.getRowIdentifiersJdbc(tableName);
            }
            if (rowIdentifiers != null) {
                for (String identifier : rowIdentifiers) {
                    rowComboBox.addItem(identifier);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Could not retrieve row identifiers for table: " + tableName, "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == deleteButton) {
            String tableName = (String) tableComboBox.getSelectedItem();
            boolean canDelete = false;

            if (tableName == null) {
                JOptionPane.showMessageDialog(this, "Please select a table.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Права проверяются на уровне сущностей, а не имен таблиц
            if (( tableName.equals("test") || tableName.equals("project_tasks") || tableName.equals("employee_projects")) && user.canDeleteFromEmployees()) {
                canDelete = true;
            }

            if (!canDelete) {
                JOptionPane.showMessageDialog(this, "У вас нет прав для удаления данных из этой таблицы.", "Ошибка", JOptionPane.ERROR_MESSAGE);
            } else {
                deleteRow(tableName); // Передаем имя сущности в deleteRow
            }
        }
    }

    private void deleteRow(String entityName) {
        String rowIdentifier = (String) rowComboBox.getSelectedItem();

        if (entityName == null || entityName.isEmpty() || rowIdentifier == null || rowIdentifier.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a table and a row to delete.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String[] parts = rowIdentifier.split(" - ");
        Long idToDelete = null;
        Long compositeEmpId = null, compositeProjId = null;
        if ("employee_projects".equals(entityName)) {
            // Ожидаем формат empId:projId - ...
            String[] keyParts = parts[0].split(":");
            if (keyParts.length != 2) {
                JOptionPane.showMessageDialog(this, "Invalid composite key format.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                compositeEmpId = Long.parseLong(keyParts[0]);
                compositeProjId = Long.parseLong(keyParts[1]);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Invalid composite key numbers.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        } else {
            try {
                idToDelete = Long.parseLong(parts[0]);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Invalid row identifier format.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        // Определяем класс сущности на основе выбранного имени
        Class<?> entityClass = null;
        boolean useJdbc = false;
        try {
            String simple = toEntityClassSimpleName(entityName);
            entityClass = Class.forName("org.example.model." + simple);
        } catch (ClassNotFoundException e) {
            useJdbc = true;
        }


        // Используем DataService для удаления сущности
        if (useJdbc) {
            try {
                if ("employee_projects".equals(entityName)) {
                    dataService.deleteEmployeeProjects(compositeEmpId, compositeProjId);
                } else {
                    dataService.deleteByIdGeneric(entityName, idToDelete);
                }
                JOptionPane.showMessageDialog(this, "Row deleted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                populateRowComboBox(entityName);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error deleting row: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        } else {
            if ("employee_projects".equals(entityName)) {
                try {
                    dataService.deleteEmployeeProjects(compositeEmpId, compositeProjId);
                    JOptionPane.showMessageDialog(this, "Row deleted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                    populateRowComboBox(entityName);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Error deleting row: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                Object entityToDelete = dataService.findById(entityClass, idToDelete);
                if (entityToDelete != null) {
                    try {
                        dataService.delete(entityToDelete);
                        JOptionPane.showMessageDialog(this, "Row deleted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                        populateRowComboBox(entityName);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Error deleting row: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                } else {
                    JOptionPane.showMessageDialog(this, "Row with ID " + idToDelete + " not found in " + entityName, "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    public void setVisible(boolean visible) {
        super.setVisible(visible);
    }
}
