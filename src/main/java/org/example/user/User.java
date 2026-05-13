package org.example.user;

public record User(String username, boolean canViewAll, boolean canInsert, boolean canDeleteFromDepartments,
                   boolean canDeleteFromEmployees) {

}

