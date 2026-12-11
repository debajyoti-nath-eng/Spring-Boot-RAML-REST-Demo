package com.example.employee.repository;

import com.example.employee.entity.Department;
import com.example.employee.entity.Employee;
import com.example.employee.entity.EmployeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data JPA repository: CRUD from {@link JpaRepository}, plus the queries the API needs. */
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    /** Derived query: is the e-mail address already used (ignoring case)? */
    boolean existsByEmailIgnoreCase(String email);

    /** Derived query: is the e-mail address used by an employee other than {@code id}? */
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    /**
     * JPQL search with optional filters: a {@code null} parameter means "any value".
     *
     * @param department the department to match, or {@code null}
     * @param status     the status to match, or {@code null}
     * @param pageable   page number, size and sort order
     * @return one page of matching employees
     */
    @Query("""
            select e from Employee e
            where (:department is null or e.department = :department)
              and (:status is null or e.status = :status)
            """)
    Page<Employee> search(@Param("department") Department department,
                          @Param("status") EmployeeStatus status,
                          Pageable pageable);
}
