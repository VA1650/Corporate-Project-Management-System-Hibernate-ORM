
package org.example.service;

import org.example.model.*;
import org.example.util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query; // Добавлен импорт

import java.io.Serializable;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.lang.reflect.Method; // Для рефлексии

public class DataService {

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

    // --- Методы для получения информации о схеме ---

    public List<String> getTableNames() {
        List<String> tableNames = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.doWork(connection -> {
                try {
                    DatabaseMetaData metaData = connection.getMetaData();
                    ResultSet tables = metaData.getTables(null, null, "%", new String[]{"TABLE"});
                    while (tables.next()) {
                        String tableName = tables.getString("TABLE_NAME");
                        // Исключаем системные таблицы SQLite и Hibernate
                        if (!tableName.startsWith("sqlite_") && !tableName.startsWith("hibernate_")) {
                            tableNames.add(tableName);
                        }
                    }
                } catch (SQLException e) {
                    System.err.println("Error getting table names: " + e.getMessage());
                    throw new RuntimeException(e);
                }
            });
        } catch (Exception e) {
            System.err.println("Error opening Hibernate session for schema info: " + e.getMessage());
            return new ArrayList<>();
        }
        return tableNames;
    }

    public List<String> getColumnNames(String tableName) {
        List<String> columnNames = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.doWork(connection -> {
                try {
                    String sql = "PRAGMA table_info(" + tableName + ")";
                    try (Statement stmt = connection.createStatement();
                         ResultSet rs = stmt.executeQuery(sql)) {
                        while (rs.next()) {
                            columnNames.add(rs.getString("name"));
                        }
                    }
                } catch (SQLException e) {
                    System.err.println("Error getting column names for table '" + tableName + "': " + e.getMessage());
                    throw new RuntimeException(e);
                }
            });
        } catch (Exception e) {
            System.err.println("Error opening Hibernate session for schema info: " + e.getMessage());
            return new ArrayList<>();
        }
        return columnNames;
    }

    // Этот метод возвращает SQL-типы, а не Java-типы
    public List<String> getColumnTypes(String tableName) {
        List<String> columnTypes = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.doWork(connection -> {
                try {
                    String sql = "PRAGMA table_info(" + tableName + ")";
                    try (Statement stmt = connection.createStatement();
                         ResultSet rs = stmt.executeQuery(sql)) {
                        while (rs.next()) {
                            columnTypes.add(rs.getString("type")); // Получаем SQL-тип
                        }
                    }
                } catch (SQLException e) {
                    System.err.println("Error getting column types for table '" + tableName + "': " + e.getMessage());
                    throw new RuntimeException(e);
                }
            });
        } catch (Exception e) {
            System.err.println("Error opening Hibernate session for schema info: " + e.getMessage());
            return new ArrayList<>();
        }
        return columnTypes;
    }

    public boolean hasEntityForTable(String tableName) {
        try {
            String simple = toEntityClassSimpleName(tableName);
            Class.forName("org.example.model." + simple);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public List<String> getPrimaryKeyColumns(String tableName) {
        List<String> pkCols = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.doWork(connection -> {
                String sql = "PRAGMA table_info(" + tableName + ")";
                try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                    while (rs.next()) {
                        int pk = rs.getInt("pk");
                        if (pk > 0) {
                            pkCols.add(rs.getString("name"));
                        }
                    }
                }
            });
        } catch (Exception e) {
            System.err.println("Error getting PK columns for table '" + tableName + "': " + e.getMessage());
        }
        return pkCols;
    }

    public List<List<String>> selectAllAsStrings(String tableName, List<String> columnNames) {
        List<List<String>> rows = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.doWork(connection -> {
                String sql = "SELECT * FROM " + tableName;
                try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                    while (rs.next()) {
                        List<String> row = new ArrayList<>();
                        for (String col : columnNames) {
                            String val = rs.getString(col);
                            row.add(val);
                        }
                        rows.add(row);
                    }
                }
            });
        } catch (Exception e) {
            System.err.println("Error selecting rows for table '" + tableName + "': " + e.getMessage());
        }
        return rows;
    }

    public void insertRowGeneric(String tableName, List<String> columnNames, List<String> values) {
        // Удалим PK-колонку с пустым значением из вставки (частый случай AUTOINCREMENT)
        List<String> pkCols = getPrimaryKeyColumns(tableName);
        List<String> cols = new ArrayList<>();
        List<String> vals = new ArrayList<>();
        for (int i = 0; i < columnNames.size(); i++) {
            String col = columnNames.get(i);
            String val = values.get(i);
            if (pkCols.contains(col) && (val == null || val.isEmpty())) {
                continue;
            }
            cols.add(col);
            vals.add(val);
        }

        if (cols.isEmpty()) return;

        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < cols.size(); i++) {
            if (i > 0) placeholders.append(",");
            placeholders.append("?");
        }
        String sql = "INSERT INTO " + tableName + " (" + String.join(",", cols) + ") VALUES (" + placeholders + ")";

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            session.doWork(connection -> {
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    for (int i = 0; i < vals.size(); i++) {
                        ps.setString(i + 1, vals.get(i));
                    }
                    ps.executeUpdate();
                }
            });
            tx.commit();
        } catch (Exception e) {
            throw new RuntimeException("Failed generic insert into '" + tableName + "': " + e.getMessage(), e);
        }
    }

    public List<String> getRowIdentifiersJdbc(String tableName) {
        List<String> ids = new ArrayList<>();
        List<String> cols = getColumnNames(tableName);
        if (cols.isEmpty()) return ids;
        List<String> pkCols = getPrimaryKeyColumns(tableName);
        String idCol = pkCols.isEmpty() ? cols.getFirst() : pkCols.getFirst();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.doWork(connection -> {
                String sql = "SELECT * FROM " + tableName;
                try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                    while (rs.next()) {
                        String label;
                        if (pkCols.size() >= 2) {
                            // составной ключ: соединяем через ':'
                            List<String> parts = new ArrayList<>();
                            for (String pk : pkCols) {
                                parts.add(rs.getString(pk));
                            }
                            label = String.join(":", parts) + " - ";
                        } else {
                            String idVal = rs.getString(idCol);
                            label = idVal + " - ";
                        }
                        // Найти подходящую отображаемую колонку (name/description/первую текстовую)
                        String display = null;
                        for (String c : cols) {
                            if (c.equalsIgnoreCase(idCol)) continue;
                            String v = rs.getString(c);
                            if (v != null && !v.isEmpty()) {
                                display = v.length() > 40 ? v.substring(0, 40) + "..." : v;
                                break;
                            }
                        }
                        ids.add(label + (display != null ? display : tableName));
                    }
                }
            });
        } catch (Exception e) {
            System.err.println("Error building row identifiers for '" + tableName + "': " + e.getMessage());
        }
        return ids;
    }

    public void deleteByIdGeneric(String tableName, long id) {
        List<String> pkCols = getPrimaryKeyColumns(tableName);
        if (pkCols.isEmpty()) throw new RuntimeException("No primary key found for table '" + tableName + "'");
        String idCol = pkCols.getFirst();
        String sql = "DELETE FROM " + tableName + " WHERE " + idCol + " = ?";
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            session.doWork(connection -> {
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setLong(1, id);
                    ps.executeUpdate();
                }
            });
            tx.commit();
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete from '" + tableName + "': " + e.getMessage(), e);
        }
    }

    public void deleteEmployeeProjects(long employeeId, long projectId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            session.createQuery("delete from Employee_projects e where e.id.employeeId = :eid and e.id.projectId = :pid")
                    .setParameter("eid", employeeId)
                    .setParameter("pid", projectId)
                    .executeUpdate();
            tx.commit();
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete Employee_projects (" + employeeId + "," + projectId + ")", e);
        }
    }

    // --- Метод для выполнения SQL CREATE TABLE ---
    public void createTable(String sqlCreateTableStatement) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction(); // Начинаем транзакцию
            session.doWork(connection -> {
                try (Statement stmt = connection.createStatement()) {
                    stmt.execute(sqlCreateTableStatement);
                } catch (SQLException e) {
                    System.err.println("Error executing CREATE TABLE: " + e.getMessage());
                    throw new RuntimeException(e); // Пробрасываем ошибку, чтобы транзакция откатилась
                }
            });
            transaction.commit(); // Коммитим транзакцию, если все прошло успешно
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback(); // Откатываем транзакцию в случае ошибки
            }
            System.err.println("Error creating table: " + e.getMessage());
            throw new RuntimeException("Failed to create table.", e);
        }
    }

    public void dropTable(String tableName, boolean force) {
        if (tableName == null || tableName.isEmpty()) {
            throw new IllegalArgumentException("Table name is required");
        }
        if (!force && hasEntityForTable(tableName)) {
            throw new RuntimeException("Table '" + tableName + "' is mapped by a JPA entity. Dropping it may break the app.");
        }
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            session.doWork(connection -> {
                try (Statement stmt = connection.createStatement()) {
                    stmt.execute("DROP TABLE IF EXISTS " + tableName);
                }
            });
            tx.commit();
        } catch (Exception e) {
            throw new RuntimeException("Failed to drop table '" + tableName + "': " + e.getMessage(), e);
        }
    }


    // --- Методы для CRUD операций ---

    public <T> void save(T entity) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            // Используем merge вместо persist
            session.merge(entity); // <-- ИЗМЕНЕНИЕ ЗДЕСЬ
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error saving entity: " + e.getMessage());
            // Выводим полный стек вызовов ошибки, чтобы увидеть реальную причину
            e.printStackTrace(); // <-- Добавим вывод стека вызовов
            throw new RuntimeException("Error saving entity", e);
        }
    }


    public <T> void update(T entity) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.merge(entity); // Для обновленных сущностей
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error updating entity: " + e.getMessage());
            throw new RuntimeException("Error updating entity", e);
        }
    }

    public <T> void delete(T entity) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.remove(entity);
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error deleting entity: " + e.getMessage());
            throw new RuntimeException("Error deleting entity", e);
        }
    }

    public <T> T findById(Class<T> entityClass, Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.find(entityClass, id);
        } catch (Exception e) {
            System.err.println("Error finding entity by ID: " + e.getMessage());
            throw new RuntimeException("Error finding entity by ID", e);
        }
    }

    // НОВЫЙ МЕТОД: Универсальный findById для любого типа ID (включая EmbeddedId)
    public <T, ID extends Serializable> T findById(Class<T> entityClass, ID id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.find(entityClass, id);
        } catch (Exception e) {
            System.err.println("Error finding entity by composite ID (" + id + ") for class " + entityClass.getSimpleName() + ": " + e.getMessage());
            throw new RuntimeException("Error finding entity by composite ID", e);
        }
    }

    public <T> List<T> findAll(Class<T> entityClass) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            String hql = getString(entityClass);

            Query<T> query = session.createQuery(hql, entityClass);
            List<T> resultList = query.list(); // Метод .list() устаревший, но работает. .getResultList() предпочтительнее.
            transaction.commit();
            return resultList;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error finding all entities of type " + entityClass.getSimpleName() + ": " + e.getMessage());
            throw new RuntimeException("Failed to fetch all entities for " + entityClass.getSimpleName(), e);
        }
    }

    // org.example.service.DataService.java, метод getString
    private static <T> String getString(Class<T> entityClass) {
        String entitySimpleName = entityClass.getSimpleName();
        String hql = "FROM " + entitySimpleName + " e"; // Даем алиас 'e' для основной сущности

        switch (entitySimpleName) {
            case "Employees" -> hql += " LEFT JOIN FETCH e.departments";
            case "Project_tasks", "Employee_projects" -> hql += " LEFT JOIN FETCH e.employees LEFT JOIN FETCH e.projects";
        }
        return hql;
    }


    // --- Специальные методы для получения идентификаторов строк (аналог getRowIdentifiers) ---

    public List<String> getRowIdentifiers(String entityClassNameFromUI) { // Переименовал, чтобы было ясно откуда пришло
        List<String> rowIdentifiers = new ArrayList<>();
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            String classNameToLoad = toEntityClassSimpleName(entityClassNameFromUI);
            Class<?> entityClass = Class.forName("org.example.model." + classNameToLoad);

            // Здесь тоже нужно использовать HQL с JOIN FETCH, если есть связанные поля,
            // чтобы избежать LazyInitializationException при доступе к ним в sb.append(fieldValue)
            String hql = "FROM " + classNameToLoad + " e";
            switch (classNameToLoad) {
                case "Employees" -> hql += " LEFT JOIN FETCH e.departments";
                case "Project_tasks", "Employee_projects" -> hql += " LEFT JOIN FETCH e.employees LEFT JOIN FETCH e.projects";
            }

            List<?> entities = session.createQuery(hql, entityClass).list();

            for (Object entity : entities) {
                StringBuilder sb = new StringBuilder();
                // Идентификатор строки: поддержка составного ключа Employee_projects
                try {
                    if (entity instanceof Employee_projects ep) {
                        Employees_ProjectsId cid = ep.getId();
                        if (cid != null) {
                            sb.append(cid.getEmployeeId()).append(":").append(cid.getProjectId()).append(" - ");
                        } else {
                            sb.append("(no key) - ");
                        }
                    } else {
                        Method getIdMethod = entityClass.getMethod("getId");
                        Object id = getIdMethod.invoke(entity);
                        sb.append(id).append(" - ");
                    }
                } catch (NoSuchMethodException e) {
                    sb.append("No standard ID (check entity or @EmbeddedId) - ");
                } catch (Exception e) {
                    sb.append("Error getting ID - ").append(e.getMessage()).append(" - ");
                }

                // Здесь используем instanceof для определения типа сущности и получения более информативного представления
                // Ⓑ* ИСПРАВЛЕНИЕ: ИМЕНА КЛАССОВ В INSTANCEOF ДОЛЖНЫ БЫТЬ С БОЛЬШОЙ БУКВЫ (PascalCase) Ⓑ*
                switch (entity) {
                    case Employees emp -> {
                        sb.append("Name: ").append(emp.getName());
                        if (emp.getDepartments() != null) {
                            sb.append(", Dept: ").append(emp.getDepartments().getName());
                        }
                    }
                    case Departments dept -> {
                        sb.append("Name: ").append(dept.getName());
                        if (dept.getLocation() != null) {
                            sb.append(", Loc: ").append(dept.getLocation());
                        }
                    }
                    case Projects proj -> {
                        sb.append("Name: ").append(proj.getName());
                        if (proj.getDescription() != null) {
                            sb.append(", Desc: ").append(proj.getDescription().length() > 30 ? proj.getDescription().substring(0, 30) + "..." : proj.getDescription());
                        }
                    }
                    case Project_tasks task -> {
                        sb.append("Task: ").append(task.getTaskDescription());
                        if (task.getProject() != null) {
                            sb.append(", Proj: ").append(task.getProject().getName());
                        }
                        if (task.getEmployees() != null) {
                            sb.append(", Emp: ").append(task.getEmployees().getName());
                        }
                        sb.append(", Status: ").append(task.getStatus());
                    }
                    case Employee_projects ep -> {
                        if (ep.getEmployees() != null) {
                            sb.append("Emp: ").append(ep.getEmployees().getName());
                        }
                        if (ep.getProject() != null) {
                            sb.append(", Proj: ").append(ep.getProject().getName());
                        }
                        if (ep.getRole() != null) {
                            sb.append(", Role: ").append(ep.getRole());
                        }
                    }
                    default ->
                        // Для всех остальных, просто используем toString()
                            sb.append(entity);
                }
                rowIdentifiers.add(sb.toString());
            }
            transaction.commit();
            return rowIdentifiers;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("Error getting row identifiers for entity " + entityClassNameFromUI + ": " + e.getMessage());
            // Добавьте обработку ClassNotFoundException здесь или выше
            throw new RuntimeException("Failed to get row identifiers.", e);
        }
    }

}