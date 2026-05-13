package org.example.model;

import jakarta.persistence.*;
import org.example.util.LocalDateAttributeConverter;
import java.time.LocalDate;

@Entity
@Table(name = "project_tasks")
public class Project_tasks {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "employee_id")
    private Employees employees;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "project_id")
    private Projects projects;

    @Column(name = "task_description", nullable = false)
    private String taskDescription;

    @Column(name = "due_date")
    @Convert(converter = LocalDateAttributeConverter.class)
    private LocalDate dueDate;

    @Column(name = "status")
    private String status; // Статус задачи (Open, In Progress, Completed)

    // Конструкторы, геттеры и сеттеры

    public Project_tasks() {
        this.status = "Open"; // Устанавливаем значение по умолчанию, как в SQL
    }

    public Project_tasks(Employees employees, Projects projects, String taskDescription, LocalDate dueDate, String status) {
        this.employees = employees;
        this.projects = projects;
        this.taskDescription = taskDescription;
        this.dueDate = dueDate;
        this.status = status;
        if (this.status == null || this.status.isEmpty()) {
            this.status = "Open"; // Обеспечиваем дефолтное значение и в Java
        }
    }

    public Project_tasks(Employees employee, Projects projects, String taskDescription, LocalDate dueDate) {
        this(employee, projects, taskDescription, dueDate, "Open");
    }

    // Геттеры и Сеттеры
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Employees getEmployees() {
        return employees;
    }

    public void setEmployee(Employees employee) {
        this.employees = employee;
    }

    public Projects getProject() {
        return projects;
    }

    public void setProject(Projects projects) {
        this.projects = projects;
    }

    public String getTaskDescription() {
        return taskDescription;
    }

    public void setTaskDescription(String taskDescription) {
        this.taskDescription = taskDescription;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "Project_tasks{" +
                "id=" + id +
                ", employee=" + (employees != null ? employees.getName() : "N/A") +
                ", Projects=" + (projects != null ? projects.getName() : "N/A") +
                ", taskDescription='" + taskDescription + '\'' +
                ", dueDate=" + dueDate +
                ", status='" + status + '\'' +
                '}';
    }
}
