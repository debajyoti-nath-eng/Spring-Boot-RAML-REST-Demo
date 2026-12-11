package com.example.employee.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.employee.entity.Department;
import com.example.employee.entity.Employee;
import com.example.employee.entity.EmployeeStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/**
 * JPA slice test against H2: {@link DataJpaTest} starts only JPA, runs data.sql (5 demo employees) and rolls
 * back after every test.
 */
@DataJpaTest
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository repository;

    @Test
    void searchWithoutFiltersReturnsEveryone() {
        Page<Employee> page = repository.search(null, null, PageRequest.of(0, 10, Sort.by("id")));

        assertThat(page.getTotalElements()).isEqualTo(5);
    }

    @Test
    void searchFiltersByDepartmentAndStatus() {
        Page<Employee> engineers = repository.search(Department.ENGINEERING, EmployeeStatus.ACTIVE,
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "salary")));

        assertThat(engineers.getContent()).extracting(Employee::getLastName).containsExactly("Kumar", "Sen");
    }

    @Test
    void searchPagesTheResult() {
        Page<Employee> second = repository.search(null, null, PageRequest.of(1, 2, Sort.by("id")));

        assertThat(second.getContent()).hasSize(2);
        assertThat(second.getTotalPages()).isEqualTo(3);
    }

    @Test
    void emailChecksIgnoreCaseAndCanExcludeOneId() {
        Employee ravi = repository.search(null, null, PageRequest.of(0, 1, Sort.by("id"))).getContent().get(0);

        assertThat(repository.existsByEmailIgnoreCase("RAVI.KUMAR@example.com")).isTrue();
        assertThat(repository.existsByEmailIgnoreCaseAndIdNot("ravi.kumar@example.com", ravi.getId())).isFalse();
        assertThat(repository.existsByEmailIgnoreCase("nobody@example.com")).isFalse();
    }

    @Test
    void versionStartsAtZeroAndIncreasesOnUpdate() {
        Employee e = repository.findAll(Sort.by("id")).get(0);
        assertThat(e.getVersion()).isZero();

        e.setJobTitle("Principal Engineer");
        Employee saved = repository.saveAndFlush(e);

        assertThat(saved.getVersion()).isEqualTo(1L);
    }
}
