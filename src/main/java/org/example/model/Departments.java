package org.example.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "departments")
public class Departments {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "location")
    private String location;

    // Связь One-to-Many с сотрудниками
    @OneToMany(mappedBy = "departments", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Employees> employees = new ArrayList<>();

    // Конструкторы, геттеры и сеттеры

    public Departments() {}

    public Departments(String name, String location) {
        this.name = name;
        this.location = location;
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

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public List<Employees> getEmployees() {
        return employees;
    }

    public void setEmployees(List<Employees> employees) {
        this.employees = employees;
    }

    // Вспомогательные методы для управления связью
    public void addEmployee(Employees employee) {
        employees.add(employee);
        employee.setDepartments(this);
    }

    public void removeEmployee(Employees employee) {
        employees.remove(employee);
        employee.setDepartments(null);
    }

    @Override
    public String toString() {
        return "Departments {" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", location='" + location + '\'' +
                '}';
    }
}
