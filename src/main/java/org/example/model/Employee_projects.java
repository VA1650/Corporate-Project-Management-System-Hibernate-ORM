package org.example.model;

import jakarta.persistence.*;
import java.util.Objects; // Импорт Objects

@Entity
@Table(name = "employee_projects")
public class Employee_projects {

    @EmbeddedId
    private Employees_ProjectsId id; // EmbeddedId - составной ключ

    @ManyToOne(fetch = FetchType.EAGER)
    @MapsId("employeeId") // Связывает employeeId из Employees_ProjectsId с этим полем
    @JoinColumn(name = "employee_id")
    private Employees employees;

    @ManyToOne(fetch = FetchType.EAGER)
    @MapsId("projectId") // Связывает projectId из Employees_ProjectsId с этим полем
    @JoinColumn(name = "project_id")
    private Projects projects;

    @Column(name = "role")
    private String role;

    // Конструкторы
    public Employee_projects() {}

    // Можно оставить конструктор, который принимает Employees и Projects,
    // и сам создает Employees_ProjectsId, если это удобно.
    // Например:
    public Employee_projects(Employees employees, Projects projects, String role) {
        this.employees = employees;
        this.projects = projects;
        this.role = role;
        // Автоматически создаем EmbeddedId
        if (employees != null && projects != null) {
            this.id = new Employees_ProjectsId(employees.getId(), projects.getId());
        }
    }

    // Геттеры и Сеттеры
    public Employees_ProjectsId getId() {
        return id;
    }

    public void setId(Employees_ProjectsId id) {
        this.id = id;
    }

    public Employees getEmployees() {
        return employees;
    }

    public void setEmployees(Employees employees) {
        this.employees = employees;
        // При установке Employees, также убедимся, что ID обновлен,
        // если он еще не установлен или создан
        if (this.id == null && employees != null && this.projects != null) {
            this.id = new Employees_ProjectsId(employees.getId(), this.projects.getId());
        } else if (this.id != null && employees != null && this.projects != null) {
            // Если ID уже есть, и мы меняем связанные сущности
            this.id.setEmployeeId(employees.getId());
        }
    }

    public Projects getProject() {
        return projects;
    }

    public void setProject(Projects projects) {
        this.projects = projects;
        // При установке Projects, также убедимся, что ID обновлен
        if (this.id == null && this.employees != null && projects != null) {
            this.id = new Employees_ProjectsId(this.employees.getId(), projects.getId());
        } else if (this.id != null && this.employees != null && projects != null) {
            // Если ID уже есть, и мы меняем связанные сущности
            this.id.setProjectId(projects.getId());
        }
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    // equals и hashCode должны быть корректными для EmbeddedId
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Employee_projects that = (Employee_projects) o;
        return Objects.equals(id, that.id); // Сравниваем по EmbeddedId
    }

    @Override
    public int hashCode() {
        return Objects.hash(id); // Хэш по EmbeddedId
    }

    @Override
    public String toString() {
        return "Employee_projects{" +
                "employeeId=" + (id != null ? id.getEmployeeId() : "N/A") +
                ", projectId=" + (id != null ? id.getProjectId() : "N/A") +
                ", role='" + role + '\'' +
                '}';
    }
}