package com.example.employee.dto;

import com.example.employee.entity.Department;
import com.example.employee.entity.EmployeeStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

/** An employee as returned by the API (RAML type {@code Employee}). */
public record EmployeeResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        Department department,
        String jobTitle,
        BigDecimal salary,
        LocalDate hireDate,
        EmployeeStatus status,
        Long version) {

    /** The HTTP entity tag for this version, for example {@code "3"} (quotes included). */
    public String etag() {
        return "\"" + version + "\"";
    }
}
