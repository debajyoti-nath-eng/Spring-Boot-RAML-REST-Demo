package com.example.employee.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.example.employee.TestData;
import com.example.employee.dto.EmployeePatchRequest;
import com.example.employee.dto.EmployeeResponse;
import com.example.employee.dto.PageResponse;
import com.example.employee.entity.Department;
import com.example.employee.entity.Employee;
import com.example.employee.entity.EmployeeStatus;
import com.example.employee.exception.DuplicateEmailException;
import com.example.employee.exception.EmployeeNotFoundException;
import com.example.employee.exception.PreconditionFailedException;
import com.example.employee.mapper.EmployeeMapper;
import com.example.employee.repository.EmployeeRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Unit tests of the service with Mockito: the repository is a {@link Mock}, the real mapper is a {@link Spy},
 * and {@link InjectMocks} builds the service through its constructor. No Spring context is started.
 */
@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    @Mock
    private EmployeeRepository repository;

    @Spy
    private EmployeeMapper mapper = new EmployeeMapper();

    @InjectMocks
    private EmployeeServiceImpl service;

    @Captor
    private ArgumentCaptor<Employee> employeeCaptor;

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        void savesTheMappedEntityAndReturnsTheResponse() {
            given(repository.existsByEmailIgnoreCase("asha.rao@example.com")).willReturn(false);
            given(repository.save(any(Employee.class))).willReturn(TestData.entity(1, 0));

            EmployeeResponse created = service.create(TestData.request());

            then(repository).should().save(employeeCaptor.capture());
            assertThat(employeeCaptor.getValue().getId()).isNull();
            assertThat(employeeCaptor.getValue().getEmail()).isEqualTo("asha.rao@example.com");
            assertThat(created.id()).isEqualTo(1L);
            assertThat(created.version()).isZero();
        }

        @Test
        void rejectsADuplicateEmailWithoutSaving() {
            given(repository.existsByEmailIgnoreCase("asha.rao@example.com")).willReturn(true);

            assertThatThrownBy(() -> service.create(TestData.request()))
                    .isInstanceOf(DuplicateEmailException.class)
                    .hasMessageContaining("asha.rao@example.com");
            then(repository).should(never()).save(any());
        }
    }

    @Nested
    @DisplayName("findById")
    class FindById {

        @Test
        void returnsTheEmployee() {
            given(repository.findById(1L)).willReturn(Optional.of(TestData.entity(1, 2)));

            assertThat(service.findById(1L)).isEqualTo(TestData.response(1, 2));
        }

        @Test
        void throwsNotFoundForAnUnknownId() {
            given(repository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.findById(99L))
                    .isInstanceOf(EmployeeNotFoundException.class)
                    .hasMessage("No employee with id 99");
        }
    }

    @Nested
    @DisplayName("replace (PUT)")
    class Replace {

        @Test
        void overwritesEveryFieldAndFlushes() {
            Employee stored = TestData.entity(1, 0);
            stored.setJobTitle("Intern");
            given(repository.findById(1L)).willReturn(Optional.of(stored));
            given(repository.existsByEmailIgnoreCaseAndIdNot("asha.rao@example.com", 1L)).willReturn(false);
            given(repository.saveAndFlush(stored)).willReturn(TestData.entity(1, 1));

            EmployeeResponse updated = service.replace(1L, TestData.request(), "\"0\"");

            assertThat(stored.getJobTitle()).isEqualTo("Software Engineer");
            assertThat(updated.version()).isEqualTo(1L);
        }

        @ParameterizedTest(name = "If-Match {0} is accepted")
        @ValueSource(strings = {"\"4\"", "W/\"4\"", "*", " "})
        void acceptsAMatchingWeakWildcardOrBlankIfMatch(String ifMatch) {
            Employee stored = TestData.entity(1, 4);
            given(repository.findById(1L)).willReturn(Optional.of(stored));
            given(repository.saveAndFlush(stored)).willReturn(stored);

            assertThat(service.replace(1L, TestData.request(), ifMatch).version()).isEqualTo(4L);
        }

        @Test
        void rejectsAStaleIfMatchWithoutSaving() {
            given(repository.findById(1L)).willReturn(Optional.of(TestData.entity(1, 5)));

            assertThatThrownBy(() -> service.replace(1L, TestData.request(), "\"4\""))
                    .isInstanceOf(PreconditionFailedException.class)
                    .hasMessageContaining("\"5\"");
            then(repository).should(never()).saveAndFlush(any());
        }

        @Test
        void rejectsAnEmailUsedByAnotherEmployee() {
            given(repository.findById(1L)).willReturn(Optional.of(TestData.entity(1, 0)));
            given(repository.existsByEmailIgnoreCaseAndIdNot("asha.rao@example.com", 1L)).willReturn(true);

            assertThatThrownBy(() -> service.replace(1L, TestData.request(), null))
                    .isInstanceOf(DuplicateEmailException.class);
            then(repository).should(never()).saveAndFlush(any());
        }
    }

    @Nested
    @DisplayName("patch (PATCH)")
    class Patch {

        @Test
        void changesOnlyTheSentFieldsAndSkipsTheEmailCheckWhenNoEmailIsSent() {
            Employee stored = TestData.entity(1, 0);
            given(repository.findById(1L)).willReturn(Optional.of(stored));
            given(repository.saveAndFlush(stored)).willReturn(stored);
            EmployeePatchRequest patch = new EmployeePatchRequest(null, null, null, Department.SALES, null,
                    new BigDecimal("91000"), EmployeeStatus.ON_LEAVE);

            EmployeeResponse r = service.patch(1L, patch, null);

            assertThat(r.department()).isEqualTo(Department.SALES);
            assertThat(r.salary()).isEqualByComparingTo("91000");
            assertThat(r.status()).isEqualTo(EmployeeStatus.ON_LEAVE);
            assertThat(r.firstName()).isEqualTo("Asha");
            then(repository).should(never()).existsByEmailIgnoreCaseAndIdNot(anyString(), any());
        }

        @Test
        void checksANewEmailAgainstOtherEmployees() {
            given(repository.findById(1L)).willReturn(Optional.of(TestData.entity(1, 0)));
            given(repository.existsByEmailIgnoreCaseAndIdNot("taken@example.com", 1L)).willReturn(true);
            EmployeePatchRequest patch = new EmployeePatchRequest(null, null, "taken@example.com", null, null,
                    null, null);

            assertThatThrownBy(() -> service.patch(1L, patch, null)).isInstanceOf(DuplicateEmailException.class);
        }

        @Test
        void throwsNotFoundForAnUnknownId() {
            given(repository.findById(5L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.patch(5L, new EmployeePatchRequest(null, null, null, null, null,
                    null, null), null)).isInstanceOf(EmployeeNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        void deletesAnExistingEmployee() {
            given(repository.existsById(3L)).willReturn(true);

            service.delete(3L);

            then(repository).should().deleteById(3L);
        }

        @Test
        void throwsNotFoundAndDeletesNothing() {
            given(repository.existsById(3L)).willReturn(false);

            assertThatThrownBy(() -> service.delete(3L)).isInstanceOf(EmployeeNotFoundException.class);
            then(repository).should().existsById(3L);
            verifyNoMoreInteractions(repository);
        }
    }

    @Nested
    @DisplayName("search")
    class Search {

        @Captor
        private ArgumentCaptor<Pageable> pageableCaptor;

        @Test
        void passesFiltersPagingAndSortingToTheRepository() {
            given(repository.search(eq(Department.ENGINEERING), eq(EmployeeStatus.ACTIVE), any(Pageable.class)))
                    .willReturn(new PageImpl<>(List.of(TestData.entity(1, 0)), PageRequest.of(2, 5), 11));

            PageResponse<EmployeeResponse> page =
                    service.search(Department.ENGINEERING, EmployeeStatus.ACTIVE, 2, 5, "salary", "desc");

            then(repository).should().search(eq(Department.ENGINEERING), eq(EmployeeStatus.ACTIVE),
                    pageableCaptor.capture());
            assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(2);
            assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(5);
            assertThat(pageableCaptor.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "salary"));
            assertThat(page.totalElements()).isEqualTo(11);
            assertThat(page.totalPages()).isEqualTo(3);
            assertThat(page.content()).hasSize(1);
        }

        @Test
        void rejectsASortPropertyOutsideTheWhitelist() {
            assertThatThrownBy(() -> service.search(null, null, 0, 20, "email", "asc"))
                    .isInstanceOf(IllegalArgumentException.class);
            then(repository).shouldHaveNoInteractions();
        }
    }
}
