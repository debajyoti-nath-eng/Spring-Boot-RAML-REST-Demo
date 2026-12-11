package com.example.employee.dto;

import com.example.employee.entity.Department;
import com.example.employee.entity.EmployeeStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Body of {@code POST /employees} and {@code PUT /employees/{id}} (RAML type {@code EmployeeRequest}).
 * The Bean Validation constraints repeat the RAML facets (minLength, maxLength, pattern, minimum, maximum).
 */
public record EmployeeRequest(
        @NotBlank @Size(max = 50) String firstName,
        @NotBlank @Size(max = 50) String lastName,
        @NotBlank @Email @Size(max = 100) String email,
        @NotNull Department department,
        @NotBlank @Size(max = 80) String jobTitle,
        @NotNull @DecimalMin("0.01") @DecimalMax("9999999.99") BigDecimal salary,
        @NotNull @PastOrPresent LocalDate hireDate,
        @NotNull EmployeeStatus status) {
}
