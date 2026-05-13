package org.example.frame;

import org.example.model.Employee_projects;
import org.example.model.Employees;
import org.example.model.Projects;
import org.example.service.DataService;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class InsertFrame extends JFrame implements ActionListener {

    private final JComboBox<String> tableComboBox;
    private final JButton addDataButton;
    private final JPanel dataEntryPanel;
    private final DataService dataService; // Заменили DatabaseConnector на DataService

    private final List<JTextField> columnTextFields = new ArrayList<>();
    private final List<String> columnTypes = new ArrayList<>();

    // Добавил поле для отображения результата SELECT
    private final JTextArea resultTextArea;

    public InsertFrame(String title, DataService dataService) { // Принимаем DataService в конструкторе
        super(title);
        this.dataService = dataService;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(800, 600);
        setLayout(new BorderLayout());

        // Create components
        tableComboBox = new JComboBox<>();
        tableComboBox.addItem("");
        resultTextArea = new JTextArea();
        resultTextArea.setEditable(false);
        addDataButton = new JButton("Add Data");
        dataEntryPanel = new JPanel();

        List<String> tableNames = dataService.getTableNames(); // Получаем имена сущностей
        for (String tableName : tableNames) {
            tableComboBox.addItem(tableName);
        }

        // При выборе таблицы теперь создаём поля ввода и отображаем данные таблицы
        tableComboBox.addActionListener(e -> {
            String selected = (String) tableComboBox.getSelectedItem();
            createDataEntryFields(selected);
            displayTableData(selected);
        });
        addDataButton.addActionListener(this);

        JPanel inputPanel = new JPanel(new GridLayout(1, 2));
        inputPanel.add(new JLabel("Table:"));
        inputPanel.add(tableComboBox);

        add(inputPanel, BorderLayout.NORTH);
        add(new JScrollPane(resultTextArea), BorderLayout.CENTER);
        add(addDataButton, BorderLayout.SOUTH);

        dataEntryPanel.setLayout(new BoxLayout(dataEntryPanel, BoxLayout.Y_AXIS));
        add(new JScrollPane(dataEntryPanel), BorderLayout.WEST);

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

    private void createDataEntryFields(String entityName) {
        dataEntryPanel.removeAll();
        columnTextFields.clear();
        columnTypes.clear(); // Возможно, этот список не нужен в таком виде, т.к. типы определяются рефлексией
        dataEntryPanel.revalidate();
        dataEntryPanel.repaint();

        if (entityName != null && !entityName.isEmpty()) {
            List<String> columnNames = dataService.getColumnNames(entityName); // Получаем имена полей сущности

            // Определяем, является ли таблица JPA-сущностью с автогенерируемым ID или композитным ключом
            // Для этих таблиц поле ID не должно быть вводимым пользователем.
            boolean isJpaEntityWithAutoId = switch (entityName) {
                case "employees", "departments", "projects", "project_tasks", "employee_projects" -> true;
                default -> false;
            };

            if (columnNames != null && !columnNames.isEmpty()) {
                for (String columnName : columnNames) {
                    // Пропускаем ID для JPA-сущностей, где ID генерируется автоматически или является композитным.
                    if (isJpaEntityWithAutoId && "id".equals(columnName)) {
                        continue;
                    }

                    JLabel label = new JLabel(columnName + ":");
                    JTextField textField = new JTextField(20);
                    columnTextFields.add(textField); // Добавляем в список для получения значений

                    JPanel rowPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
                    rowPanel.add(label);
                    rowPanel.add(textField);
                    dataEntryPanel.add(rowPanel);
                }
                dataEntryPanel.revalidate();
                dataEntryPanel.repaint();
            } else {
                JOptionPane.showMessageDialog(this, "Could not retrieve column names for table: " + entityName, "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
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
        if (e.getSource() == addDataButton) {
            String entityName = (String) tableComboBox.getSelectedItem(); // Имя сущности
            if (entityName == null || entityName.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please select a table.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (entityName.equals("test") || entityName.equals("project_tasks") || entityName.equals("employee_projects") || entityName.equals("projects")) {
                insertData(entityName); // Передаем имя сущности
                // после вставки обновим отображение
                displayTableData(entityName);
            } else {
                JOptionPane.showMessageDialog(this, "У вас нет прав для добавления данных в эту таблицу.", "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void insertData(String entityName) {
        if (entityName == null || entityName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a table.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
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

        List<String> columnNames = dataService.getColumnNames(entityName); // Имена полей
        // Для Employee_projects исключаем колонку id из списка (составной ключ)
        if (("employee_projects".equals(entityName) || "employees".equals(entityName) || "departments".equals(entityName) || "projects".equals(entityName) || "project_tasks".equals(entityName)) && !useJdbc) {
            columnNames = new ArrayList<>(columnNames);
            columnNames.remove("id");
        }

        try {
            if (useJdbc) {
                // JDBC-вставка без Entity
                List<String> values = new ArrayList<>();
                for (int i = 0; i < columnNames.size(); i++) {
                    values.add(columnTextFields.get(i).getText());
                }
                dataService.insertRowGeneric(entityName, columnNames, values);
            } else {
                // Создаем экземпляр сущности
                Object newEntity = entityClass.getDeclaredConstructor().newInstance();

                if ("Employee_projects".equals(entityClass.getSimpleName())) {
                    try {
                        // Находим JTextFields для employee_id, project_id и role
                        List<String> allColumnNames = dataService.getColumnNames(entityName); // Получаем актуальные имена столбцов
                        JTextField employeeIdField = null;
                        JTextField projectIdField = null;
                        JTextField roleField = null;

                        // Определяем индексы нужных полей
                        int empIdIndex = allColumnNames.indexOf("employee_id");
                        int projIdIndex = allColumnNames.indexOf("project_id");
                        int roleIndex = allColumnNames.indexOf("role");

                        // Получаем сами JTextFieldы, используя индексы
                        if (empIdIndex != -1 && empIdIndex < columnTextFields.size()) {
                            employeeIdField = columnTextFields.get(empIdIndex);
                        }
                        if (projIdIndex != -1 && projIdIndex < columnTextFields.size()) {
                            projectIdField = columnTextFields.get(projIdIndex);
                        }
                        if (roleIndex != -1 && roleIndex < columnTextFields.size()) {
                            roleField = columnTextFields.get(roleIndex);
                        }

                        if (employeeIdField == null || projectIdField == null) {
                            JOptionPane.showMessageDialog(this, "Error finding required fields (employee_id/project_id) for Employee_projects.", "Error", JOptionPane.ERROR_MESSAGE);
                            return;
                        }

                        String empIdText = employeeIdField.getText().trim();
                        String projIdText = projectIdField.getText().trim();

                        if (empIdText.isEmpty() || projIdText.isEmpty()) {
                            JOptionPane.showMessageDialog(this, "Employee ID and Project ID are required for Employee_projects.", "Error", JOptionPane.ERROR_MESSAGE);
                            return;
                        }

                        Long empId = Long.parseLong(empIdText);
                        Long projId = Long.parseLong(projIdText);

                        // Получаем связанные сущности Employees и Projects
                        Class<?> empClass = Class.forName("org.example.model.Employees");
                        Object empEntity = dataService.findById(empClass, empId); // Используем DataService.findById<T, ID>
                        if (empEntity == null) {
                            JOptionPane.showMessageDialog(this, "Employee with ID " + empId + " not found.", "Error", JOptionPane.ERROR_MESSAGE);
                            return;
                        }

                        Class<?> projClass = Class.forName("org.example.model.Projects");
                        Object projEntity = dataService.findById(projClass, projId); // Используем DataService.findById<T, ID>
                        if (projEntity == null) {
                            JOptionPane.showMessageDialog(this, "Project with ID " + projId + " not found.", "Error", JOptionPane.ERROR_MESSAGE);
                            return;
                        }

                        // Создаем новую сущность Employee_projects
                        Employee_projects ep = new Employee_projects();
                        ep.setEmployees((Employees) empEntity);
                        ep.setProject((Projects) projEntity);
                        if (roleField != null && !roleField.getText().trim().isEmpty()) {
                            ep.setRole(roleField.getText().trim());
                        }

                        // Создаем и устанавливаем EmbeddedId
                        Class<?> idClass = Class.forName("org.example.model.Employees_ProjectsId");
                        // Используем конструктор Employees_ProjectsId(Long, Long)
                        Object embeddedId = idClass.getDeclaredConstructor(Long.class, Long.class).newInstance(empId, projId);
                        Method setIdMethod = entityClass.getMethod("setId", idClass); // Получаем метод setId(Employees_ProjectsId)
                        setIdMethod.invoke(ep, embeddedId);

                        // Сохраняем сущность
                        dataService.save(ep);

                        // Очищаем поля ввода
                        employeeIdField.setText("");
                        projectIdField.setText("");
                        if (roleField != null) roleField.setText("");

                        JOptionPane.showMessageDialog(this, "Data inserted successfully for Employee_projects!", "Success", JOptionPane.INFORMATION_MESSAGE);
                        return; // Выходим из метода insertData, т.к. вставка завершена

                    } catch (NumberFormatException ex) {
                        JOptionPane.showMessageDialog(this, "Invalid number format for Employee ID or Project ID.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    } catch (ClassNotFoundException | NoSuchMethodException | java.lang.reflect.InvocationTargetException | InstantiationException | IllegalAccessException e) {
                        e.printStackTrace(); // Отладочный вывод
                        JOptionPane.showMessageDialog(this, "Error processing Employee_projects: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                }

                // Получаем значения из текстовых полей и устанавливаем их в сущность
                for (int i = 0; i < columnNames.size(); i++) {
                String columnName = columnNames.get(i);
                JTextField textField = columnTextFields.get(i);
                String text = textField.getText();

                // Спец. обработка ID и FK-колонок
               /* if ("id".equals(columnName)) {
                    // Если ID пустой — пропускаем, Идентификатор автогенерируется
                    if (text != null && !text.isEmpty()) {
                        try {
                            Long idVal = Long.parseLong(text);
                            java.lang.reflect.Method setId = entityClass.getMethod("setId", Long.class);
                            setId.invoke(newEntity, idVal);
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(this, "Invalid id: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                            return;
                        }
                    }
                    continue;
                }*/

                if ("employee_id".equals(columnName) || "project_id".equals(columnName) || "department_id".equals(columnName) || "departments_id".equals(columnName)) {
                    try {
                        if (text == null || text.isEmpty()) continue;
                        Long fkId = Long.parseLong(text);
                        Class<?> fkClass;
                        String[] setterCandidates;
                        if ("employee_id".equals(columnName)) {
                            fkClass = Class.forName("org.example.model.Employees");
                            setterCandidates = new String[]{"setEmployee", "setEmployees"};
                        } else if ("project_id".equals(columnName)) {
                            fkClass = Class.forName("org.example.model.Projects");
                            setterCandidates = new String[]{"setProject", "setProjects"};
                        } else { // department_id or departments_id
                            fkClass = Class.forName("org.example.model.Departments");
                            setterCandidates = new String[]{"setDepartment", "setDepartments"};
                        }
                        Object ref = dataService.findById(fkClass, fkId);
                        if (ref == null) {
                            JOptionPane.showMessageDialog(this, "Referenced entity not found for " + columnName + " = " + fkId, "Error", JOptionPane.ERROR_MESSAGE);
                            return;
                        }
                        boolean set = false;
                        for (String setterName : setterCandidates) {
                            try {
                                java.lang.reflect.Method setter = entityClass.getMethod(setterName, fkClass);
                                setter.invoke(newEntity, ref);
                                set = true;
                                break;
                            } catch (NoSuchMethodException ignored) { }
                        }
                        if (!set) {
                            JOptionPane.showMessageDialog(this, "No suitable setter for " + columnName, "Error", JOptionPane.ERROR_MESSAGE);
                            return;
                        }
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Error setting FK " + columnName + ": " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    continue;
                }

                    // Обычные поля
                String prop = toCamelCase(columnName);
                String setterName = "set" + Character.toUpperCase(prop.charAt(0)) + prop.substring(1);
                java.lang.reflect.Method setter;
                try {
                    setter = findSetterMethod(entityClass, setterName);
                } catch (NoSuchMethodException e1) {
                    // Колонка не маппится на поле сущности — пропускаем тихо
                    continue;
                }
                try {
                    convertAndSetValue(newEntity, setter, text);
                } catch (IllegalArgumentException | DateTimeParseException ex) {
                    JOptionPane.showMessageDialog(this, "Invalid data format for column " + columnName + ": " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Error setting value for column " + columnName + ": " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                }

                // Если это Employee_projects, убедимся, что EmbeddedId установлен
                if ("Employee_projects".equals(entityClass.getSimpleName())) {
                    try {
                        java.lang.reflect.Method getEmp = entityClass.getMethod("getEmployees");
                        java.lang.reflect.Method getProj = entityClass.getMethod("getProject");
                        Object emp = getEmp.invoke(newEntity);
                        Object proj = getProj.invoke(newEntity);
                        java.lang.reflect.Method getEmpId = emp != null ? emp.getClass().getMethod("getId") : null;
                        java.lang.reflect.Method getProjId = proj != null ? proj.getClass().getMethod("getId") : null;
                        if (getEmpId != null && getProjId != null) {
                            Long eid = (Long) getEmpId.invoke(emp);
                            Long pid = (Long) getProjId.invoke(proj);
                            Class<?> idClass = Class.forName("org.example.model.Employees_ProjectsId");
                            Object embedded = idClass.getDeclaredConstructor(Long.class, Long.class).newInstance(eid, pid);
                            java.lang.reflect.Method setId = entityClass.getMethod("setId", idClass);
                            setId.invoke(newEntity, embedded);
                        }
                    } catch (Exception ignore) { }
                }

                // Сохраняем сущность через DataService
                dataService.save(newEntity);
            }
            JOptionPane.showMessageDialog(this, "Data inserted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);

            // Очищаем поля ввода
            for (JTextField textField : columnTextFields) {
                textField.setText("");
            }

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error creating or saving entity: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Вспомогательный метод: находит setter-метод с нужным типом
    private java.lang.reflect.Method findSetterMethod(Class<?> entityClass, String setterName) throws NoSuchMethodException {
        // Сначала пробуем String
        try {
            return entityClass.getMethod(setterName, String.class);
        } catch (NoSuchMethodException e) {
            // Потом пробуем Long, Integer, Double, LocalDate
            try {
                return entityClass.getMethod(setterName, Long.class);
            } catch (NoSuchMethodException ignored) {}
            try {
                return entityClass.getMethod(setterName, Integer.class);
            } catch (NoSuchMethodException ignored) {}
            try {
                return entityClass.getMethod(setterName, Double.class);
            } catch (NoSuchMethodException ignored) {}
            try {
                return entityClass.getMethod(setterName, LocalDate.class);
            } catch (NoSuchMethodException ignored) {}
            // Пробуем также примитивные типы
            try {
                return entityClass.getMethod(setterName, long.class);
            } catch (NoSuchMethodException ignored) {}
            try {
                return entityClass.getMethod(setterName, int.class);
            } catch (NoSuchMethodException ignored) {}
            try {
                return entityClass.getMethod(setterName, double.class);
            } catch (NoSuchMethodException ignored) {}

            // Если не нашли - выбрасываем исключение
            throw new NoSuchMethodException("Setter method not found: " + setterName);
        }
    }

    // Вспомогательный метод: конвертирует и устанавливает значение поля
    private void convertAndSetValue(Object entity, java.lang.reflect.Method setter, String text) throws Exception {
        Class<?>[] parameterTypes = setter.getParameterTypes();
        if (parameterTypes.length != 1) {
            throw new IllegalArgumentException("Setter method must have one parameter.");
        }

        Class<?> parameterType = parameterTypes[0];

        // Вызываем setter с правильным типом
        if (parameterType == String.class) {
            setter.invoke(entity, text);
        } else if (parameterType == Long.class) {
            if (text == null || text.isEmpty()) {
                setter.invoke(entity, (Long) null); // Допускаем null для Long
            } else {
                setter.invoke(entity, Long.parseLong(text));
            }
        } else if (parameterType == Integer.class) {
            if (text == null || text.isEmpty()) {
                setter.invoke(entity, (Integer) null); // Допускаем null для Integer
            } else {
                setter.invoke(entity, Integer.parseInt(text));
            }
        } else if (parameterType == Double.class) {
            if (text == null || text.isEmpty()) {
                setter.invoke(entity, (Double) null); // Допускаем null для Double
            } else {
                setter.invoke(entity, Double.parseDouble(text));
            }
        } else if (parameterType == java.time.LocalDate.class) {
            if (text == null || text.isEmpty()) {
                setter.invoke(entity, (java.time.LocalDate) null);
            } else {
                // Поддержка нескольких форматов дат
                java.time.LocalDate ld;
                java.time.format.DateTimeFormatter[] fmts = new java.time.format.DateTimeFormatter[]{
                        java.time.format.DateTimeFormatter.ISO_LOCAL_DATE, // yyyy-MM-dd
                        java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"),
                        java.time.format.DateTimeFormatter.ofPattern("yyyy.MM.dd"),
                        java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd")
                };
                java.time.format.DateTimeParseException last = null;
                for (java.time.format.DateTimeFormatter f : fmts) {
                    try {
                        ld = java.time.LocalDate.parse(text, f);
                        setter.invoke(entity, ld);
                        return;
                    } catch (java.time.format.DateTimeParseException ex) {
                        last = ex;
                    }
                }
                throw last;
            }
        } else if (parameterType == long.class) {
            setter.invoke(entity, (text == null || text.isEmpty()) ? 0L : Long.parseLong(text));
        } else if (parameterType == int.class) {
            setter.invoke(entity, (text == null || text.isEmpty()) ? 0 : Integer.parseInt(text));
        } else if (parameterType == double.class) {
            setter.invoke(entity, (text == null || text.isEmpty()) ? 0.0 : Double.parseDouble(text));
        } else {
            throw new IllegalArgumentException("Unsupported parameter type: " + parameterType.getName());
        }
    }


    // Новый метод: отображает содержимое таблицы, подставляя имя сотрудника/проекта вместо соответствующих id
    private void displayTableData(String entityName) {
        if (entityName == null || entityName.isEmpty()) {
            resultTextArea.setText("");
            return;
        }

        List<String> columnNames = dataService.getColumnNames(entityName); // Имена полей
        if (columnNames == null || columnNames.isEmpty()) {
            resultTextArea.setText("Could not retrieve column names for table: " + entityName);
            return;
        }

        // Получаем все сущности этого типа
        Class<?> entityClass = null;
        boolean useJdbc = false;
        try {
            String simple = toEntityClassSimpleName(entityName);
            entityClass = Class.forName("org.example.model." + simple);
        } catch (ClassNotFoundException e) {
            useJdbc = true;
        }

        // Для Employee_projects исключаем колонку id из отображения (составной ключ)
        List<String> displayColumnNames = new ArrayList<>(columnNames);
        if ("employee_projects".equals(entityName) && !useJdbc) {
            displayColumnNames.remove("id");
        }

        StringBuilder sb = new StringBuilder();
        // Заголовок (имена колонок)
        for (int i = 0; i < displayColumnNames.size(); i++) {
            sb.append(displayColumnNames.get(i));
            if (i < displayColumnNames.size() - 1) sb.append(" | ");
        }
        sb.append("\n");
        sb.append("-".repeat(Math.max(0, sb.length() - 1)));
        sb.append("\n");

        if (useJdbc) {
            List<List<String>> rows = dataService.selectAllAsStrings(entityName, columnNames);
            if (rows == null || rows.isEmpty()) {
                resultTextArea.setText("No data found in " + entityName);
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
            resultTextArea.setText(sb.toString());
            return;
        }

        List<?> entities = dataService.findAll(entityClass);
        if (entities == null || entities.isEmpty()) {
            resultTextArea.setText("No data found in " + entityName);
            return;
        }

        // Строки данных
        for (Object entity : entities) {
            for (int i = 0; i < displayColumnNames.size(); i++) {
                String columnName = displayColumnNames.get(i);
                try {
                    Object value;
                    if ("department_id".equals(columnName) && entityClass.getSimpleName().equals("Employees")) {
                        java.lang.reflect.Method getDep = entityClass.getMethod("getDepartments");
                        Object dep = getDep.invoke(entity);
                        if (dep != null) {
                            java.lang.reflect.Method getDepId = dep.getClass().getMethod("getId");
                            value = getDepId.invoke(dep);
                        } else {
                            value = null;
                        }
                    } else {
                        boolean b = entityClass.getSimpleName().equals("Project_tasks") || entityClass.getSimpleName().equals("Employee_projects");
                        if ("employee_id".equals(columnName) && b) {
                            java.lang.reflect.Method getEmp = entityClass.getMethod("getEmployees");
                            Object emp = getEmp.invoke(entity);
                            if (emp != null) {
                                java.lang.reflect.Method getEmpId = emp.getClass().getMethod("getId");
                                value = getEmpId.invoke(emp);
                            } else {
                                value = null;
                            }
                        } else if ("project_id".equals(columnName) && b) {
                            java.lang.reflect.Method getProj = entityClass.getMethod("getProject");
                            Object proj = getProj.invoke(entity);
                            if (proj != null) {
                                java.lang.reflect.Method getProjId = proj.getClass().getMethod("getId");
                                value = getProjId.invoke(proj);
                            } else {
                                value = null;
                            }
                        } else if ("id".equals(columnName) && entityClass.getSimpleName().equals("Employee_projects")) {
                            java.lang.reflect.Method getId = entityClass.getMethod("getId");
                            Object cid = getId.invoke(entity);
                            if (cid != null) {
                                java.lang.reflect.Method ge = cid.getClass().getMethod("getEmployeeId");
                                java.lang.reflect.Method gp = cid.getClass().getMethod("getProjectId");
                                value = ge.invoke(cid) + ":" + gp.invoke(cid);
                            } else {
                                value = null;
                            }
                        } else if ("start_date".equals(columnName) || "end_date".equals(columnName) || "due_date".equals(columnName)) {
                            String prop = toCamelCase(columnName);
                            String getterName = "get" + Character.toUpperCase(prop.charAt(0)) + prop.substring(1);
                            java.lang.reflect.Method getter = entityClass.getMethod(getterName);
                            Object v = getter.invoke(entity);
                            value = (v != null) ? v.toString() : null;
                        } else {
                            String prop = toCamelCase(columnName);
                            String getterName = "get" + Character.toUpperCase(prop.charAt(0)) + prop.substring(1);
                            java.lang.reflect.Method getter = entityClass.getMethod(getterName);
                            value = getter.invoke(entity);
                        }
                    }
                    String cell = (value != null) ? value.toString() : "NULL";
                    sb.append(cell);
                } catch (Exception ex) {
                    sb.append("Error getting value for ").append(columnName);
                }
                if (i < displayColumnNames.size() - 1) sb.append(" | ");
            }
            sb.append("\n");
        }

        resultTextArea.setText(sb.toString());
    }

    public void setVisible(boolean visible) {
        super.setVisible(visible);
    }
}
