package com.example.employee.mapper;

import com.example.employee.dto.EmployeePatchRequest;
import com.example.employee.dto.EmployeeRequest;
import com.example.employee.dto.EmployeeResponse;
import com.example.employee.entity.Employee;
import org.springframework.stereotype.Component;

/** Converts between the {@link Employee} entity and the API records. Plain code, no reflection. */
@Component
public class EmployeeMapper {

    /** Creates a new (unsaved) entity from a request. */
    public Employee toEntity(EmployeeRequest request) {
        Employee e = new Employee();
        copy(request, e);
        return e;
    }

    /** Overwrites every field of {@code target} with the request (PUT semantics). */
    public void copy(EmployeeRequest request, Employee target) {
        target.setFirstName(request.firstName().trim());
        target.setLastName(request.lastName().trim());
        target.setEmail(request.email().trim().toLowerCase());
        target.setDepartment(request.department());
        target.setJobTitle(request.jobTitle().trim());
        target.setSalary(request.salary());
        target.setHireDate(request.hireDate());
        target.setStatus(request.status());
    }

    /** Copies only the non-null fields of the patch (PATCH semantics). */
    public void applyPatch(EmployeePatchRequest patch, Employee target) {
        if (patch.firstName() != null) {
            target.setFirstName(patch.firstName().trim());
        }
        if (patch.lastName() != null) {
            target.setLastName(patch.lastName().trim());
        }
        if (patch.email() != null) {
            target.setEmail(patch.email().trim().toLowerCase());
        }
        if (patch.department() != null) {
            target.setDepartment(patch.department());
        }
        if (patch.jobTitle() != null) {
            target.setJobTitle(patch.jobTitle().trim());
        }
        if (patch.salary() != null) {
            target.setSalary(patch.salary());
        }
        if (patch.status() != null) {
            target.setStatus(patch.status());
        }
    }

    /** Converts an entity to the response record. */
    public EmployeeResponse toResponse(Employee e) {
        return new EmployeeResponse(e.getId(), e.getFirstName(), e.getLastName(), e.getEmail(),
                e.getDepartment(), e.getJobTitle(), e.getSalary(), e.getHireDate(), e.getStatus(),
                e.getVersion());
    }
}
