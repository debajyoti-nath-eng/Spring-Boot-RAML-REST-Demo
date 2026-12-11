package com.example.employee.dto;

import com.example.employee.entity.Department;
import com.example.employee.entity.EmployeeStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Body of {@code PATCH /employees/{id}} (RAML type {@code EmployeePatch}). Every field is optional:
 * {@code null} means "leave unchanged", so the constraints only apply to the fields that are sent.
 */
public record EmployeePatchRequest(
        @Size(min = 1, max = 50) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String firstName,
        @Size(min = 1, max = 50) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String lastName,
        @Email @Size(max = 100) String email,
        Department department,
        @Size(min = 1, max = 80) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String jobTitle,
        @DecimalMin("0.01") @DecimalMax("9999999.99") BigDecimal salary,
        EmployeeStatus status) {
}
