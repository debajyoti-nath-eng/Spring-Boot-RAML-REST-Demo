package com.example.employee.exception;

/** Thrown when no employee has the requested id; mapped to 404 Not Found. */
public class EmployeeNotFoundException extends RuntimeException {

    private final Long id;

    public EmployeeNotFoundException(Long id) {
        super("No employee with id " + id);
        this.id = id;
    }

    public Long getId() {
        return id;
    }
}
