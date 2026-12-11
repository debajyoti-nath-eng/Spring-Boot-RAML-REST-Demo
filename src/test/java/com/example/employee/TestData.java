package com.example.employee;

import com.example.employee.dto.EmployeeRequest;
import com.example.employee.dto.EmployeeResponse;
import com.example.employee.entity.Department;
import com.example.employee.entity.Employee;
import com.example.employee.entity.EmployeeStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Shared test fixtures. */
public final class TestData {

    private TestData() {
    }

    public static EmployeeRequest request() {
        return new EmployeeRequest("Asha", "Rao", "asha.rao@example.com", Department.ENGINEERING,
                "Software Engineer", new BigDecimal("85000.00"), LocalDate.of(2024, 4, 1), EmployeeStatus.ACTIVE);
    }

    public static Employee entity(long id, long version) {
        Employee e = new Employee();
        e.setId(id);
        e.setFirstName("Asha");
        e.setLastName("Rao");
        e.setEmail("asha.rao@example.com");
        e.setDepartment(Department.ENGINEERING);
        e.setJobTitle("Software Engineer");
        e.setSalary(new BigDecimal("85000.00"));
        e.setHireDate(LocalDate.of(2024, 4, 1));
        e.setStatus(EmployeeStatus.ACTIVE);
        e.setVersion(version);
        return e;
    }

    public static EmployeeResponse response(long id, long version) {
        return new EmployeeResponse(id, "Asha", "Rao", "asha.rao@example.com", Department.ENGINEERING,
                "Software Engineer", new BigDecimal("85000.00"), LocalDate.of(2024, 4, 1), EmployeeStatus.ACTIVE,
                version);
    }
}
