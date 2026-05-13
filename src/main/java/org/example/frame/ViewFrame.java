
package org.example.frame;

import org.example.service.DataService;
import org.example.user.User;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public class ViewFrame extends JFrame implements ActionListener {

    private final JComboBox<String> tableComboBox;
    private final JTextArea resultTextArea;
    private final JButton executeButton;
    private final DataService dataService; // Заменили DatabaseConnector на DataService
    private final User user;

    public ViewFrame(String title, DataService dataService, User user) { // Принимаем DataService в конструкторе
        super(title);
        this.dataService = dataService;
        this.user = user;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(800, 600);
        setLayout(new BorderLayout());

        tableComboBox = new JComboBox<>();
        tableComboBox.addItem("");
        resultTextArea = new JTextArea();
        resultTextArea.setEditable(false);
        executeButton = new JButton("Execute");

        List<String> tableNames = dataService.getTableNames(); // Получаем имена сущностей
        for (String tableName : tableNames) {
            tableComboBox.addItem(tableName);
        }

        executeButton.addActionListener(this);

        JPanel inputPanel = new JPanel();
        inputPanel.setLayout(new FlowLayout());
        inputPanel.add(new JLabel("Table:"));
        inputPanel.add(tableComboBox);

        add(inputPanel, BorderLayout.NORTH);
        add(new JScrollPane(resultTextArea), BorderLayout.CENTER);
        add(executeButton, BorderLayout.SOUTH);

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

    private String toCamelCase(String snake) {
        if (snake == null || snake.isEmpty()) return snake;
        if (!snake.contains("_")) return snake;
        String[] parts = snake.split("_");
        StringBuilder sb = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            String p = parts[i];
            if (p.isEmpty()) continue;
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.toString();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == executeButton) {
            String entityName = (String) tableComboBox.getSelectedItem();

            if (entityName == null || entityName.isEmpty()) {
                resultTextArea.setText("Please select a table.");
                return;
            }

            // Пример проверки прав: просмотр всех данных
            if (!user.canViewAll()) {
                JOptionPane.showMessageDialog(this, "You do not have permission to view all data.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            displayTableData(entityName);
        }
    }


    // Метод для отображения данных таблицы через DataService, с использованием рефлексии
    private void displayTableData(String entityNameFromUI) {
        resultTextArea.setText("");
        if (entityNameFromUI == null || entityNameFromUI.isEmpty()) {
            resultTextArea.setText("Please select a table.");
            return;
        }

        String simple = toEntityClassSimpleName(entityNameFromUI);
        try {
            List<String> columnNames = dataService.getColumnNames(entityNameFromUI);
            if (columnNames == null || columnNames.isEmpty()) {
                resultTextArea.setText("Could not retrieve column names for table: " + entityNameFromUI);
                return;
            }

            // Определяем класс сущности. Если не JPA-сущность, переключаемся на JDBC.
            Class<?> entityClass = null;
            boolean useJdbc = false;
            try {
                entityClass = Class.forName("org.example.model." + simple);
            } catch (ClassNotFoundException cnfe) {
                useJdbc = true;
            }

            StringBuilder sb = new StringBuilder();
            List<String> displayColumnNames = new ArrayList<>(columnNames);

            // Для Employee_projects и Project_tasks мы хотим заменить employee_id/project_id на имена
            // Но мы не хотим удалять эти колонки из списка, чтобы сохранить порядок.
            // Вместо этого, мы будем их специфически обрабатывать при выводе.

            // Заголовок (имена колонок)
            for (int i = 0; i < displayColumnNames.size(); i++) {
                sb.append(displayColumnNames.get(i));
                if (i < displayColumnNames.size() - 1) sb.append(" | ");
            }
            sb.append("\n");
            sb.append("-".repeat(Math.max(0, sb.length() - 1)));
            sb.append("\n");

            // --- ОБНОВЛЕННЫЙ БЛОК: Вывод данных для JPA-сущностей ---
            if (!useJdbc) {
                List<?> entities = dataService.findAll(entityClass); // Используем findAll с JOIN FETCH
                if (entities == null || entities.isEmpty()) {
                    resultTextArea.setText("No data found in " + entityNameFromUI);
                    return;
                }

                for (Object entity : entities) {
                    for (int i = 0; i < displayColumnNames.size(); i++) {
                        String columnName = displayColumnNames.get(i);
                        Object value = null; // Будет хранить значение для текущей ячейки

                        try {
                            if ("id".equals(columnName) && entityClass.getSimpleName().equals("Employee_projects")) {
                                // Специальная обработка для составного ID Employee_projects
                                Method getId = entityClass.getMethod("getId");
                                Object compositeId = getId.invoke(entity); // Получаем Employees_ProjectsId
                                if (compositeId != null) {
                                    Method getEmpId = compositeId.getClass().getMethod("getEmployeeId");
                                    Method getProjId = compositeId.getClass().getMethod("getProjectId");
                                    value = getEmpId.invoke(compositeId) + ":" + getProjId.invoke(compositeId);
                                } else {
                                    value = null;
                                }
                            } else if ("employee_id".equals(columnName)) {
                                // Если текущая таблица - Project_tasks или Employee_projects,
                                // и колонка - employee_id, отображаем имя сотрудника
                                if (entityClass.getSimpleName().equals("Project_tasks")) {
                                    Method getEmployees = entityClass.getMethod("getEmployees");
                                    Object employee = getEmployees.invoke(entity); // Получаем объект Employees
                                    if (employee != null) {
                                        Method getName = employee.getClass().getMethod("getName");
                                        value = getName.invoke(employee); // Получаем имя сотрудника
                                    } else {
                                        value = "N/A (Employee)";
                                    }
                                } else if (entityClass.getSimpleName().equals("Employee_projects")) {
                                    Method getEmployees = entityClass.getMethod("getEmployees");
                                    Object employee = getEmployees.invoke(entity); // Получаем объект Employees
                                    if (employee != null) {
                                        Method getName = employee.getClass().getMethod("getName");
                                        value = getName.invoke(employee); // Получаем имя сотрудника
                                    } else {
                                        value = "N/A (Employee)";
                                    }
                                } else if (entityClass.getSimpleName().equals("Employees")) {
                                    // Если это таблица Employees и колонка department_id
                                    // Это уже обрабатывалось в других местах, но для полноты
                                    // employee_id не существует в таблице Employees, так что этот блок
                                    // здесь вряд ли сработает, но оставлю его для структуры.
                                    value = "N/A";
                                } else {
                                    // Для других таблиц, где employee_id - это просто число
                                    String prop = toCamelCase(columnName);
                                    String getterName = "get" + Character.toUpperCase(prop.charAt(0)) + prop.substring(1);
                                    Method getter = entityClass.getMethod(getterName);
                                    value = getter.invoke(entity);
                                }
                            } else if ("project_id".equals(columnName)) {
                                // Если текущая таблица - Project_tasks или Employee_projects,
                                // и колонка - project_id, отображаем имя проекта
                                if (entityClass.getSimpleName().equals("Project_tasks")) {
                                    Method getProject = entityClass.getMethod("getProject");
                                    Object project = getProject.invoke(entity); // Получаем объект Projects
                                    if (project != null) {
                                        Method getName = project.getClass().getMethod("getName");
                                        value = getName.invoke(project); // Получаем имя проекта
                                    } else {
                                        value = "N/A (Project)";
                                    }
                                } else if (entityClass.getSimpleName().equals("Employee_projects")) {
                                    Method getProject = entityClass.getMethod("getProject");
                                    Object project = getProject.invoke(entity); // Получаем объект Projects
                                    if (project != null) {
                                        Method getName = project.getClass().getMethod("getName");
                                        value = getName.invoke(project); // Получаем имя проекта
                                    } else {
                                        value = "N/A (Project)";
                                    }
                                } else {
                                    // Для других таблиц, где project_id - это просто число
                                    String prop = toCamelCase(columnName);
                                    String getterName = "get" + Character.toUpperCase(prop.charAt(0)) + prop.substring(1);
                                    Method getter = entityClass.getMethod(getterName);
                                    value = getter.invoke(entity);
                                }
                            }
                            // --- Существующая логика для department_id и других полей (не изменяем) ---
                            else if ("department_id".equals(columnName) && entityClass.getSimpleName().equals("Employees")) {
                                Method getDep = entityClass.getMethod("getDepartments");
                                Object dep = getDep.invoke(entity);
                                if (dep != null) {
                                    Method getName = dep.getClass().getMethod("getName"); // Получаем имя департамента
                                    value = getName.invoke(dep);
                                } else {
                                    value = "N/A (Department)";
                                }
                            } else if ("start_date".equals(columnName) || "end_date".equals(columnName) || "due_date".equals(columnName)) {
                                String prop = toCamelCase(columnName);
                                String getterName = "get" + Character.toUpperCase(prop.charAt(0)) + prop.substring(1);
                                Method getter = entityClass.getMethod(getterName);
                                Object v = getter.invoke(entity);
                                value = (v != null) ? v.toString() : null;
                            } else {
                                // Общая логика для всех остальных полей
                                String prop = toCamelCase(columnName);
                                String getterName = "get" + Character.toUpperCase(prop.charAt(0)) + prop.substring(1);
                                Method getter = entityClass.getMethod(getterName);
                                value = getter.invoke(entity);
                            }

                            String cell = (value != null) ? value.toString() : "NULL";
                            sb.append(cell);

                        } catch (Exception ex) {
                            sb.append("Error: ").append(columnName);
                            System.err.println("Error getting value for " + columnName + " in " + entityClass.getSimpleName() + ": " + ex.getMessage());
                        }
                        if (i < displayColumnNames.size() - 1) sb.append(" | ");
                    }
                    sb.append("\n");
                }
            } else {
                // --- Существующая логика для JDBC-таблиц (не изменяем) ---
                List<List<String>> rows = dataService.selectAllAsStrings(entityNameFromUI, columnNames);
                if (rows == null || rows.isEmpty()) {
                    resultTextArea.setText("No data found in " + entityNameFromUI);
                    return;
                }
                for (List<String> row : rows) {
                    for (int i = 0; i < columnNames.size(); i++) {
                        String cell = (i < row.size() && row.get(i) != null) ? row.get(i) : "NULL";
                        sb.append(cell);
                        if (i < columnNames.size() - 1) sb.append(" | ");
                    }
                    sb.append("\n");
                }
            }

            resultTextArea.setText(sb.toString());
        } catch (Exception e) {
            resultTextArea.setText("An error occurred: " + e.getMessage());
            e.printStackTrace(); // Для более подробного вывода ошибки
        }
    }


    public void setVisible(boolean visible) {
        super.setVisible(visible);
    }
} // Конец класса
