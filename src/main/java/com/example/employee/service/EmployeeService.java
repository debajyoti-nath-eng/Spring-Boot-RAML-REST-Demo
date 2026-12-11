package com.example.employee.service;

import com.example.employee.dto.EmployeePatchRequest;
import com.example.employee.dto.EmployeeRequest;
import com.example.employee.dto.EmployeeResponse;
import com.example.employee.dto.PageResponse;
import com.example.employee.entity.Department;
import com.example.employee.entity.EmployeeStatus;

/**
 * Business operations on employees. The controller depends on this interface, so controller tests can
 * replace it with a Mockito mock.
 */
public interface EmployeeService {

    /** One page of employees, optionally filtered by department and status. */
    PageResponse<EmployeeResponse> search(Department department, EmployeeStatus status,
                                          int page, int size, String sort, String direction);

    /** One employee; throws {@code EmployeeNotFoundException} if the id does not exist. */
    EmployeeResponse findById(Long id);

    /** Creates an employee; throws {@code DuplicateEmailException} if the e-mail is taken. */
    EmployeeResponse create(EmployeeRequest request);

    /** Replaces every field (PUT). {@code ifMatch} is the optional If-Match header. */
    EmployeeResponse replace(Long id, EmployeeRequest request, String ifMatch);

    /** Changes only the fields sent (PATCH). {@code ifMatch} is the optional If-Match header. */
    EmployeeResponse patch(Long id, EmployeePatchRequest patch, String ifMatch);

    /** Deletes an employee; throws {@code EmployeeNotFoundException} if the id does not exist. */
    void delete(Long id);
}
