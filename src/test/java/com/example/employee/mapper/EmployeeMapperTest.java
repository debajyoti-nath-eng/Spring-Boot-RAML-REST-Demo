package com.example.employee.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.employee.TestData;
import com.example.employee.dto.EmployeePatchRequest;
import com.example.employee.dto.EmployeeRequest;
import com.example.employee.dto.EmployeeResponse;
import com.example.employee.entity.Department;
import com.example.employee.entity.Employee;
import com.example.employee.entity.EmployeeStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Plain JUnit 5 test: the mapper has no dependencies, so no Spring and no mocks are needed. */
class EmployeeMapperTest {

    private final EmployeeMapper mapper = new EmployeeMapper();

    @Test
    void toEntityTrimsTextAndLowerCasesTheEmail() {
        EmployeeRequest request = new EmployeeRequest("  Asha ", " Rao", " Asha.Rao@Example.COM ",
                Department.HR, " Recruiter ", new BigDecimal("50000"), LocalDate.of(2023, 1, 2),
                EmployeeStatus.ON_LEAVE);

        Employee e = mapper.toEntity(request);

        assertThat(e.getId()).isNull();
        assertThat(e.getFirstName()).isEqualTo("Asha");
        assertThat(e.getLastName()).isEqualTo("Rao");
        assertThat(e.getEmail()).isEqualTo("asha.rao@example.com");
        assertThat(e.getJobTitle()).isEqualTo("Recruiter");
        assertThat(e.getStatus()).isEqualTo(EmployeeStatus.ON_LEAVE);
    }

    @Test
    void applyPatchChangesOnlyTheFieldsThatAreSent() {
        Employee e = TestData.entity(1, 0);
        EmployeePatchRequest patch = new EmployeePatchRequest(null, null, null, null,
                "Senior Software Engineer", new BigDecimal("98000.00"), null);

        mapper.applyPatch(patch, e);

        assertThat(e.getJobTitle()).isEqualTo("Senior Software Engineer");
        assertThat(e.getSalary()).isEqualByComparingTo("98000.00");
        assertThat(e.getFirstName()).isEqualTo("Asha");
        assertThat(e.getEmail()).isEqualTo("asha.rao@example.com");
        assertThat(e.getDepartment()).isEqualTo(Department.ENGINEERING);
    }

    @Test
    void toResponseCopiesEveryFieldAndBuildsAQuotedEtag() {
        EmployeeResponse r = mapper.toResponse(TestData.entity(7, 3));

        assertThat(r).isEqualTo(new EmployeeResponse(7L, "Asha", "Rao", "asha.rao@example.com",
                Department.ENGINEERING, "Software Engineer", new BigDecimal("85000.00"),
                LocalDate.of(2024, 4, 1), EmployeeStatus.ACTIVE, 3L));
        assertThat(r.etag()).isEqualTo("\"3\"");
    }
}
