package org.example.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "employees")
public class Employees {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY) // Связь Many-to-One с Department
    @JoinColumn(name = "department_id") // Имя столбца внешнего ключа
    private Departments departments;

    @Column(name = "salary")
    private Double salary; // SQLite REAL обычно мапится на Double

    // Связь One-to-Many с Project_tasks
    @OneToMany(mappedBy = "employees", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Project_tasks> projectTasks = new ArrayList<>();

    // Связь One-to-Many с Employee_projects (для many-to-many с дополнительным полем)
    @OneToMany(mappedBy = "employees", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Employee_projects> Employee_Projects = new ArrayList<>();

    // Конструкторы, геттеры и сеттеры

    public Employees() {}

    public Employees(String name, Departments departments, Double salary) {
        this.name = name;
        this.departments = departments;
        this.salary = salary;
    }

    // Геттеры и Сеттеры
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Departments getDepartments() {
        return departments;
    }

    public void setDepartments(Departments departments) {
        this.departments = departments;
    }

    public Double getSalary() {
        return salary;
    }

    public void setSalary(Double salary) {
        this.salary = salary;
    }

    public List<Project_tasks> getProjectTasks() {
        return projectTasks;
    }

    public void setProjectTasks(List<Project_tasks> projectTasks) {
        this.projectTasks = projectTasks;
    }

    public List<Employee_projects> getEmployee_Projects() {
        return Employee_Projects;
    }

    public void setEmployee_Projects(List<Employee_projects> Employee_Projects) {
        this.Employee_Projects = Employee_Projects;
    }

    // Вспомогательные методы для управления связью с Project_tasks
    public void addProjectTasks(Project_tasks task) {
        projectTasks.add(task);
        task.setEmployee(this);
    }

    public void removeProjectTask(Project_tasks task) {
        projectTasks.remove(task);
        task.setEmployee(null);
    }

    // Вспомогательные методы для управления связью с Employee_projects
    public void addProject(Employee_projects Employee_Projects) {
        this.Employee_Projects.add(Employee_Projects);
        Employee_Projects.setEmployees(this);
    }

    public void removeProject(Employee_projects Employee_Projects) {
        this.Employee_Projects.remove(Employee_Projects);
        Employee_Projects.setEmployees(null);
    }

    @Override
    public String toString() {
        return "Employee{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", department=" + (departments != null ? departments.getName() : "N/A") +
                ", salary=" + salary +
                '}';
    }
}
