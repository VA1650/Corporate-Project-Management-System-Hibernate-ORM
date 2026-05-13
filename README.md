# Corporate Project Management System (Hibernate ORM)

A robust Java-based ERP tool designed to manage company infrastructure, including departments, employees, cross-functional projects, and task tracking. This version represents a full migration from low-level JDBC to **Hibernate 6**, implementing a sophisticated Data Access Layer.

---

## 🏗 Business Domain Model
The system models a complex relational schema typical for enterprise environments:
* **Departments**: Organizational units and hierarchy.
* **Employees**: Staff members with role-based attributes and permissions.
* **Projects**: Company initiatives with deadlines and status tracking.
* **Employee_Projects**: A many-to-many relationship managing team assignments.
* **Project_Tasks**: Granular task management linked to specific projects.

## 🛠 Tech Stack
* **Core:** Java 21+
* **ORM:** Hibernate 6.4.4.Final
* **Database:** SQLite (via Community Dialects)
* **GUI:** Java Swing (Dynamic Frame Architecture)
* **Logging:** SLF4J + Logback
* **Build Tool:** Maven

## 🌟 Key Features

### 1. Dynamic Data Management
* **Automated UI Generation:** The system introspects Hibernate Entities to dynamically build input forms and data tables.
* **Smart Relation Mapping:** Foreign keys are automatically resolved to human-readable names (e.g., displaying "Marketing Dept" instead of `dept_id: 4`) through Object-Relational Mapping.

### 2. Role-Based Access Control (RBAC)
A custom security layer evaluates the `User` context before allowing operations:
* **View Restrictions:** Prevents unauthorized access to sensitive project data or departments.
* **Mutation Guards:** Logic-level checks ensure only users with specific flags (e.g., `canDeleteFromEmployees`) can modify critical records.

### 3. Enterprise-Grade Persistence
* **Transaction Management:** Robust `commit/rollback` protocols implemented in `DataService` for data integrity.
* **Custom Converters:** Uses `LocalDateAttributeConverter` for seamless handling of modern Java Time API with SQLite.
* **Optimization:** Implements Lazy Loading for associations to minimize memory footprint during heavy UI operations.

## 📂 Project Structure
* `frame/` — Swing-based UI (View, Insert, Delete, CreateTable frames).
* `model/` — JPA-annotated Entities representing the DB schema.
* `service/` — `DataService` layer managing the `SessionFactory` and business logic.
* `util/` — Configuration utilities, `HibernateUtil`, and Type Converters.

## 🚀 How to Run

1. **Maven Sync:** Ensure all dependencies from `pom.xml` are downloaded.
2. **Database:** Place your `company.db` file in the project root.
3. **Configure:** Check `hibernate.cfg.xml` for correct driver and dialect settings.
4. **Launch:** Run `MainFrame.java` to start the application.

---
*Developed as an evolution of JDBC practices into modern Java ORM standards.*
