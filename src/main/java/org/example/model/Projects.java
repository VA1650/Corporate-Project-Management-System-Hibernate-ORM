package org.example.model;

import jakarta.persistence.*;
import org.example.util.LocalDateAttributeConverter;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "projects")
public class Projects {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "start_date")
    @Convert(converter = LocalDateAttributeConverter.class)
    private LocalDate startDate; // Использование java.time.LocalDate для DATE

    @Column(name = "end_date")
    @Convert(converter = LocalDateAttributeConverter.class)
    private LocalDate endDate;

    // Связь One-to-Many с Project_tasks
    @OneToMany(mappedBy = "projects", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Project_tasks> projectTasks = new ArrayList<>();

    // Связь One-to-Many с Employee_projects (для many-to-many с дополнительным полем)
    @OneToMany(mappedBy = "projects", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Employee_projects> Employee_Projects = new ArrayList<>();

    // Конструкторы, геттеры и сеттеры

    public Projects() {}

    public Projects(String name, String description, LocalDate startDate, LocalDate endDate) {
        this.name = name;
        this.description = description;
        this.startDate = startDate;
        this.endDate = endDate;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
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
    public void addProjectTask(Project_tasks task) {
        projectTasks.add(task);
        task.setProject(this);
    }

    public void removeProjectTask(Project_tasks task) {
        projectTasks.remove(task);
        task.setProject(null);
    }

    // Вспомогательные методы для управления связью с Employee_projects
    public void addEmployeeProject(Employee_projects Employee_Projects) {
        this.Employee_Projects.add(Employee_Projects);
        Employee_Projects.setProject(this);
    }

    public void removeEmployeeProject(Employee_projects Employee_Projects) {
        this.Employee_Projects.remove(Employee_Projects);
        Employee_Projects.setProject(null);
    }

    @Override
    public String toString() {
        return "Projects{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", startDate=" + startDate +
                ", endDate=" + endDate +
                '}';
    }
}
